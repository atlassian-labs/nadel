package graphql.nadel.query

import graphql.Directives.DeferDirective
import graphql.execution.UnknownOperationException
import graphql.language.DirectivesContainer
import graphql.language.Document
import graphql.language.Field
import graphql.language.FragmentDefinition
import graphql.language.FragmentSpread
import graphql.language.NamedNode
import graphql.language.Selection
import graphql.nadel.engine.util.fastAll
import graphql.nadel.engine.util.fastAny
import graphql.nadel.engine.util.fastFirstOrNull
import graphql.nadel.engine.util.fastFlatMapTo
import graphql.nadel.engine.util.fastFlatten
import graphql.nadel.engine.util.fastFold
import graphql.nadel.engine.util.fastForEach
import graphql.nadel.engine.util.fastGroupBy
import graphql.nadel.engine.util.fastGroupByTo
import graphql.nadel.engine.util.fastMap
import graphql.nadel.engine.util.fastMapNotNullToSet
import graphql.nadel.engine.util.fastMapTo
import graphql.nadel.engine.util.fastMapValues
import graphql.nadel.engine.util.getField
import graphql.nadel.engine.util.getOperationDefinitionOrNull
import graphql.nadel.engine.util.hasSelections
import graphql.nadel.engine.util.operationKind
import graphql.nadel.engine.util.toObjectTypes
import graphql.nadel.engine.util.unwrapAll
import graphql.nadel.engine.util.whenSelection
import graphql.nadel.query.argument.NadelArgument
import graphql.nadel.query.error.NadelParseOperationMaxDepthExceededException
import graphql.nadel.query.error.NadelParseOperationMaxFieldCountExceededException
import graphql.nadel.util.dfs
import graphql.schema.GraphQLFieldsContainer
import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLSchema
import graphql.schema.GraphQLUnmodifiedType
import java.util.IdentityHashMap

class NadelOperationFactory(
    private val schema: GraphQLSchema,
    private val document: Document,
    operationName: String?,
    private val maxFieldCount: Int,
    private val maxDepthCount: Int,
    private val deferSupport: Boolean,
    cache: NadelOperationFactoryCache?,
    @Deprecated("Legacy defer compatibility only")
    private val legacyDeferMerging: Boolean,
) {
    private val operationDefinition = document.getOperationDefinitionOrNull(operationName) ?: throw UnknownOperationException(operationName)
    private val operationName: String? = operationDefinition.name
    private val operationType = operationDefinition.operationKind.getType(schema)!!
    private val variablesDefinitions = operationDefinition.variableDefinitions.associateBy { it.name }

    private val cache = cache ?: NadelOperationFactoryCache(NadelOperationFactoryLocalCache)

    private val definitionsByName = document.definitions
        .fastGroupBy {
            if (it is NamedNode<*>) {
                it.name
            } else {
                null
            }
        }

    /**
     * Used to pass around sibling [Selection]s with a [NadelIncludeDependsOn] in cases where the depends on needs to be inherited.
     */
    private data class ChildSelectionSet(
        val selections: List<Selection<*>>,
        val typeCondition: GraphQLUnmodifiedType,
        val originalTypeCondition: GraphQLUnmodifiedType,
        val includeDependsOn: NadelIncludeDependsOn,
    )

    /**
     * This is akin to a flattened version of [Selection] objects.
     *
     * This is used to represent [Field] objects under one branch.
     *
     * Other values like [typeCondition] are derived from parent [FragmentSpread] etc.
     *
     * e.g.
     *
     * ```graphql
     * {
     *   echo
     * }
     * ```
     *
     * Turns into `SelectedField(Field(name=echo), isDeferred=false, typeCondition=null, includeDependsOn=True)`
     *
     *
     * And
     *
     * ```graphql
     * {
     *   ... on Thing @include(if: $queryEcho) {
     *     echo
     *   }
     * }
     * ```
     *
     * Turns into `SelectedField(Field(name=echo), isDeferred=false, typeCondition=Thing, includeDependsOn=VariableTrue(name=queryEcho))`
     */
    private data class SelectedField(
        val field: Field,
        val originalTypeConditions: List<GraphQLUnmodifiedType>,
        val includeDependsOn: NadelIncludeDependsOn,
        val deferExecution: NadelDeferExecution?,
    )

    private class ParseState {
        val fieldDirectives = IdentityHashMap<NadelField, MutableList<NadelConditionalDirective>>()
        private var fieldCount: Int = 0

        fun incrementFieldCount(): Int {
            return ++fieldCount
        }
    }

    /**
     * Used to keep track of which [FragmentDefinition]s have already been visited with a given context.
     * Visiting them again would only yield duplicate [SelectedField]s.
     */
    private data class FragmentVisit(
        val fragmentDefinition: FragmentDefinition,
        val typeConditions: List<GraphQLUnmodifiedType>,
        val originalTypeConditions: List<GraphQLUnmodifiedType>,
        val includeDependsOn: NadelIncludeDependsOn,
        val deferExecution: NadelDeferExecution?,
    )

    fun create(): NadelOperation {
        // Though maybe these should throw instead, or this should be a result object
        val selectionSets = listOf(
            ChildSelectionSet(operationDefinition.selectionSet.selections, operationType, operationType, NadelIncludeDependsOn.True),
        )

        val state = ParseState()
        val topLevelFields = makeFields(
            state = state,
            depth = 1,
            selectionSets = selectionSets,
        )

        // Exclude fields replaced during merging so the cached operation does not retain discarded subtrees
        val fieldDirectives = IdentityHashMap<NadelField, List<NadelConditionalDirective>>()
        topLevelFields.forEach { root ->
            dfs(root, { it.children.values.fastFlatten() }) { field ->
                state.fieldDirectives[field]?.let { directives ->
                    fieldDirectives[field] = directives
                }
            }
        }

        return NadelOperation(
            schema = schema,
            variableDefinitions = operationDefinition.variableDefinitions,
            operationKind = operationDefinition.operationKind,
            operationName = operationDefinition.name,
            topLevelFields = topLevelFields,
            fieldDirectives = fieldDirectives,
            operationDirectives = operationDefinition.directives,
        )
    }

    private fun makeFields(
        state: ParseState,
        depth: Int,
        selectionSets: List<ChildSelectionSet>,
    ): List<NadelField> {
        if (depth > maxDepthCount) {
            throw NadelParseOperationMaxDepthExceededException(maxDepthCount)
        }

        val selectedFieldsBySignature = groupSelectedFieldsBySignature(selectionSets)
        val mergedFields = ArrayList<NadelField>(selectedFieldsBySignature.size)
        for ((mergeKey, selectedFieldGroup) in selectedFieldsBySignature) {
            mergedFields.add(
                makeMergedField(
                    state = state,
                    groupObjectTypeName = mergeKey.objectTypeName,
                    groupFieldAlias = mergeKey.alias,
                    groupFieldName = mergeKey.fieldName,
                    groupArguments = mergeKey.arguments,
                    selectedFieldGroup = selectedFieldGroup,
                    depth = depth,
                ),
            )
        }

        val fields = ArrayList<NadelField>(mergedFields.size)
        for (resultKeyFields in mergedFields.fastGroupBy { it.resultKey }.values) {
            if (resultKeyFields.size == 1) {
                fields.add(resultKeyFields[0])
            } else {
                for (mergeKeyFields in resultKeyFields.fastGroupBy { NadelFieldMergeKey(it) }.values) {
                    fields.add(mergeFields(state, mergeKeyFields))
                }
            }
        }
        return fields
    }

    private fun groupSelectedFieldsBySignature(
        selectionSets: List<ChildSelectionSet>,
    ): Map<NadelFieldSignatureKey, List<SelectedField>> {
        val selectedFieldsBySignature = LinkedHashMap<NadelFieldSignatureKey, MutableList<SelectedField>>()
        val deferExecutionFactory = NadelDeferExecutionFactory(variablesDefinitions)
        val visitedSelectionSets = HashSet<ChildSelectionSet>()
        val visitedFragments = HashSet<FragmentVisit>()

        selectionSets.fastForEach { selectionSet ->
            if (!visitedSelectionSets.add(selectionSet)) {
                return@fastForEach
            }
            forEachSelectedField(
                visitedFragments = visitedFragments,
                typeConditions = listOf(selectionSet.typeCondition),
                originalTypeConditions = listOf(selectionSet.originalTypeCondition),
                selections = selectionSet.selections,
                includeDependsOn = selectionSet.includeDependsOn,
                deferExecution = null,
                deferExecutionFactory = deferExecutionFactory,
            ) { selectedField, objectTypeConditions ->
                getFieldsWithDeferFallbacks(selectedField).fastForEach { expandedField ->
                    objectTypeConditions.fastForEach { objectTypeCondition ->
                        val signatureKey = NadelFieldSignatureKey.from(
                            schema = schema,
                            objectTypeCondition = objectTypeCondition,
                            field = expandedField.field,
                            variableDefinitions = variablesDefinitions,
                            deferExecution = if (legacyDeferMerging) null else expandedField.deferExecution,
                        )
                        selectedFieldsBySignature.getOrPut(signatureKey, ::ArrayList).add(expandedField)
                    }
                }
            }
        }

        return selectedFieldsBySignature
    }

    private fun getFieldsWithDeferFallbacks(
        selectedField: SelectedField,
    ): List<SelectedField> {
        val execution = selectedField.deferExecution
            ?: return listOf(selectedField)

        val deferredInclude = selectedField.includeDependsOn.and(execution.includeDependsOn)
        val deferredFields = if (deferredInclude != NadelIncludeDependsOn.False) {
            listOf(selectedField.copy(includeDependsOn = deferredInclude))
        } else {
            emptyList()
        }

        val fallbackInclude = selectedField.includeDependsOn.and(execution.includeDependsOn.not())
        val fallbackFields = if (fallbackInclude != NadelIncludeDependsOn.False) {
            getFieldsWithDeferFallbacks(
                selectedField.copy(
                    includeDependsOn = fallbackInclude,
                    deferExecution = execution.parent,
                ),
            )
        } else {
            emptyList()
        }

        return deferredFields + fallbackFields
    }

    private fun makeMergedField(
        state: ParseState,
        groupObjectTypeName: String,
        groupFieldAlias: String?,
        groupFieldName: String,
        groupArguments: Map<String, NadelArgument>,
        selectedFieldGroup: List<SelectedField>,
        depth: Int,
    ): NadelField {
        val mergedIncludeCondition = selectedFieldGroup.fastFold(NadelIncludeDependsOn.False as NadelIncludeDependsOn) { acc, next ->
            acc.or(next.includeDependsOn)
        }

        val deferredExecutionConditions = if (legacyDeferMerging) {
            makeLegacyDeferredExecutionConditions(selectedFieldGroup)
        } else {
            emptyMap()
        }

        val hasChildren = selectedFieldGroup.fastAny {
            it.field.hasSelections()
        }

        val children = if (hasChildren) {
            makeChildren(
                state = state,
                groupObjectTypeName = groupObjectTypeName,
                groupFieldName = groupFieldName,
                selectedFieldGroup = selectedFieldGroup,
                depth = depth,
            ).ifEmpty {
                val placeholder = makeEmptyChildrenPlaceholder(groupObjectTypeName, groupFieldName, depth)
                mapOf(placeholder.resultKey to setOf(placeholder))
            }
        } else {
            emptyMap()
        }

        if (state.incrementFieldCount() > maxFieldCount) {
            throw NadelParseOperationMaxFieldCountExceededException(maxFieldCount)
        }

        return NadelField(
            schema = schema,
            variableDefinitions = variablesDefinitions,
            objectTypeNames = setOf(groupObjectTypeName),
            narrowedObjectTypeNames = hasNarrowedObjectTypeNames(selectedFieldGroup),
            fieldName = groupFieldName,
            alias = groupFieldAlias,
            arguments = groupArguments,
            children = children,
            include = mergedIncludeCondition,
            deferredExecutions = selectedFieldGroup.fastMapNotNullToSet { it.deferExecution },
            level = depth,
            deferredExecutionConditions = deferredExecutionConditions,
        ).also { field ->
            val directives = ArrayList<NadelConditionalDirective>()
            selectedFieldGroup.fastForEach { selectedField ->
                selectedField.field.directives.fastForEach { directive ->
                    directives.add(
                        NadelConditionalDirective(
                            dependsOn = selectedField.includeDependsOn,
                            directive = directive,
                        ),
                    )
                }
            }

            if (directives.isNotEmpty()) {
                state.fieldDirectives[field] = directives
            }
        }
    }

    @Deprecated("Legacy defer compatibility only")
    private fun makeLegacyDeferredExecutionConditions(
        selectedFieldGroup: List<SelectedField>,
    ): Map<NadelDeferExecution, NadelIncludeDependsOn> {
        var conditions: LinkedHashMap<NadelDeferExecution, NadelIncludeDependsOn>? = null
        selectedFieldGroup.fastForEach { selectedField ->
            val execution = selectedField.deferExecution ?: return@fastForEach
            (conditions ?: LinkedHashMap<NadelDeferExecution, NadelIncludeDependsOn>().also { conditions = it })
                .merge(execution, selectedField.includeDependsOn) { first, second -> first.or(second) }
        }
        return conditions ?: emptyMap()
    }

    private fun makeChildren(
        state: ParseState,
        groupObjectTypeName: String,
        groupFieldName: String,
        selectedFieldGroup: List<SelectedField>,
        depth: Int,
    ): Map<String, Set<NadelField>> {
        val outputType = schema.getField(groupObjectTypeName, groupFieldName)!!.type.unwrapAll()

        return makeFields(
            state = state,
            depth = depth + 1,
            selectionSets = selectedFieldGroup
                .fastMap { selectedField ->
                    val parentConditions = selectedField.includeDependsOn

                    val originalOutputType = schema.getField(
                        selectedField.originalTypeConditions.last() as GraphQLFieldsContainer,
                        groupFieldName,
                    )!!
                        .type
                        .unwrapAll()

                    ChildSelectionSet(
                        selections = selectedField.field.selectionSet.selections,
                        typeCondition = outputType,
                        originalTypeCondition = originalOutputType,
                        includeDependsOn = parentConditions,
                    )
                },
        )
            .fastGroupByTo(
                groupFactory = ::LinkedHashSet,
                keySelector = { it.resultKey },
            )
    }

    /**
     * Visits every [Field] in [selections] as a [SelectedField], flattening fragments,
     * alongside the object types its type conditions resolve to.
     */
    private fun forEachSelectedField(
        visitedFragments: MutableSet<FragmentVisit>,
        typeConditions: List<GraphQLUnmodifiedType>,
        originalTypeConditions: List<GraphQLUnmodifiedType>,
        selections: List<Selection<*>>,
        includeDependsOn: NadelIncludeDependsOn,
        deferExecution: NadelDeferExecution?,
        deferExecutionFactory: NadelDeferExecutionFactory,
        onField: (SelectedField, List<GraphQLObjectType>) -> Unit,
    ) {
        var _memoizeObjectTypeCondition: List<GraphQLObjectType>? = null // Reuse between different field selections

        selections.fastForEach { selection ->
            val selectionIncludeCondition = includeDependsOn.and(getIncludeDependsOn(selection))

            selection.whenSelection(
                field = { field ->
                    val objectTypeConditions = _memoizeObjectTypeCondition ?: getObjectTypeConditions(typeConditions)
                        .also { _memoizeObjectTypeCondition = it }
                    onField(
                        SelectedField(
                            field = field,
                            originalTypeConditions = originalTypeConditions,
                            includeDependsOn = selectionIncludeCondition,
                            deferExecution = deferExecution,
                        ),
                        objectTypeConditions,
                    )
                },
                fragmentSpread = { fragmentSpread ->
                    val fragmentDefinition = definitionsByName[fragmentSpread.name]?.single() as FragmentDefinition
                    val fragmentTypeCondition = schema.getType(fragmentDefinition.typeCondition.name) as GraphQLUnmodifiedType
                    val typeConditions = typeConditions + fragmentTypeCondition
                    val originalTypeConditions = originalTypeConditions + fragmentTypeCondition
                    val deferExecution = fragmentSpread.getDeferExecutionOrNull(typeConditions, deferExecution, deferExecutionFactory) ?: deferExecution

                    val fragmentVisit = FragmentVisit(
                        fragmentDefinition = fragmentDefinition,
                        typeConditions = typeConditions,
                        originalTypeConditions = originalTypeConditions,
                        includeDependsOn = selectionIncludeCondition,
                        deferExecution = deferExecution,
                    )
                    if (!visitedFragments.add(fragmentVisit)) {
                        return@whenSelection
                    }

                    forEachSelectedField(
                        visitedFragments = visitedFragments,
                        typeConditions = typeConditions,
                        originalTypeConditions = originalTypeConditions,
                        selections = fragmentDefinition.selectionSet.selections,
                        includeDependsOn = selectionIncludeCondition,
                        deferExecution = deferExecution,
                        deferExecutionFactory = deferExecutionFactory,
                        onField = onField,
                    )
                },
                inlineFragment = { inlineFragment ->
                    val fragmentTypeCondition = inlineFragment.typeCondition
                        ?.let { typeCondition ->
                            schema.getType(typeCondition.name) as GraphQLUnmodifiedType
                        }

                    val typeConditions = if (fragmentTypeCondition == null) typeConditions else (typeConditions + fragmentTypeCondition)
                    val originalTypeConditions = if (fragmentTypeCondition == null) originalTypeConditions else (originalTypeConditions + fragmentTypeCondition)
                    val deferExecution = inlineFragment.getDeferExecutionOrNull(typeConditions, deferExecution, deferExecutionFactory) ?: deferExecution

                    forEachSelectedField(
                        visitedFragments = visitedFragments,
                        typeConditions = typeConditions,
                        originalTypeConditions = originalTypeConditions,
                        selections = inlineFragment.selectionSet.selections,
                        includeDependsOn = selectionIncludeCondition,
                        deferExecution = deferExecution,
                        deferExecutionFactory = deferExecutionFactory,
                        onField = onField,
                    )
                },
            )
        }
    }

    private fun getObjectTypeConditions(typeCondition: GraphQLUnmodifiedType): List<GraphQLObjectType> {
        return getObjectTypeConditions(listOf(typeCondition))
    }

    private fun getObjectTypeConditions(typeConditions: List<GraphQLUnmodifiedType>): List<GraphQLObjectType> {
        return cache.getObjectTypeConditions(typeConditions) { conditions ->
            val objectTypeConditions = conditions.first().toObjectTypes(schema).toMutableList()
            for (index in 1 until conditions.size) {
                val possibleOutputTypes = cache.getPossibleObjectTypes(conditions[index]) { type ->
                    type.toObjectTypes(schema).toSet()
                }
                objectTypeConditions.retainAll { it in possibleOutputTypes }

                // Short circuit if the field selection is impossible
                if (objectTypeConditions.isEmpty()) {
                    return@getObjectTypeConditions emptyList()
                }
            }
            objectTypeConditions
        }
    }

    private fun hasNarrowedObjectTypeNames(selectedFields: List<SelectedField>): Boolean {
        // If originalTypeConditions is a singleton list then it means no fragment was appended to narrow
        if (selectedFields.fastAll { it.originalTypeConditions.size == 1 }) {
            return false
        }

        if (selectedFields.size == 1) {
            val conditions = selectedFields.single().originalTypeConditions
            return getObjectTypeConditions(conditions).size != getObjectTypeConditions(conditions.first()).size
        }

        val unrestrictedType = selectedFields.fastFirstOrNull { it.originalTypeConditions.size == 1 }
            ?.originalTypeConditions?.first()
        if (unrestrictedType != null && selectedFields.fastAll { it.originalTypeConditions.first() == unrestrictedType }) {
            return false
        }

        val originalConditions = selectedFields.fastMapTo(LinkedHashSet()) { it.originalTypeConditions }

        return cache.getNarrowingResult(originalConditions) { conditions ->
            val selectedTypes = conditions.flatMapTo(HashSet()) {
                getObjectTypeConditions(it)
            }

            !conditions.all { typeConditions ->
                getObjectTypeConditions(typeConditions.first()).all { type ->
                    type in selectedTypes
                }
            }
        }
    }

    private fun mergeFields(
        state: ParseState,
        fields: List<NadelField>,
    ): NadelField {
        if (fields.size == 1) {
            return fields.single()
        }

        val first = fields.first()

        val newChildren = first.children.fastMapValues { (resultKey, children) ->
            children.mapTo(LinkedHashSet()) { child ->
                mergeFields(
                    state,
                    fields.fastMap { field ->
                        field.children.getValue(resultKey).single { candidate ->
                            if (child.narrowedObjectTypeNames) {
                                child == candidate
                            } else {
                                child.mergeEquals(candidate)
                            }
                        }
                    },
                )
            }
        }

        return first.copy(
            objectTypeNames = fields.fastFlatMapTo(LinkedHashSet()) { it.objectTypeNames },
            children = newChildren,
        ).also { field ->
            val directives = fields.fastFlatMapTo(ArrayList()) {
                state.fieldDirectives[it].orEmpty()
            }
            if (directives.isNotEmpty()) {
                state.fieldDirectives[field] = directives
            }
        }
    }

    private fun makeEmptyChildrenPlaceholder(
        groupObjectTypeName: String,
        groupFieldName: String,
        depth: Int,
    ): NadelField {
        val objectTypeName = schema.getField(groupObjectTypeName, groupFieldName)!!
            .type
            .unwrapAll()
            .toObjectTypes(schema)
            .first()
            .name

        return NadelField.makeTypeNameField(
            schema = schema,
            objectTypeNames = setOf(objectTypeName),
            alias = NadelField.placeholderTypenameField,
            level = depth + 1,
        )
    }

    private fun DirectivesContainer<*>.getDeferExecutionOrNull(
        typeConditions: List<GraphQLUnmodifiedType>,
        parent: NadelDeferExecution?,
        deferExecutionFactory: NadelDeferExecutionFactory,
    ): NadelDeferExecution? {
        return if (deferSupport && hasDirective(DeferDirective.name)) {
            deferExecutionFactory.create(
                directive = getDirectives(DeferDirective.name).single(),
                objectTypeConditions = getObjectTypeConditions(typeConditions),
                parent = parent,
            )
        } else {
            null
        }
    }

    private fun getIncludeDependsOn(selection: Selection<*>): NadelIncludeDependsOn {
        if ((selection as DirectivesContainer<*>).directives.isEmpty()) {
            return NadelIncludeDependsOn.True
        }
        return getIncludeDependsOn(variablesDefinitions, selection)
    }
}
