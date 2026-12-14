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
import graphql.nadel.engine.util.getField
import graphql.nadel.engine.util.getOperationDefinitionOrNull
import graphql.nadel.engine.util.groupByTo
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
import kotlin.sequences.forEach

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
        .groupBy {
            if (it is NamedNode<*>) {
                it.name
            } else {
                null
            }
        }

    /**
     * Used to pass around a [Selection] with a [NadelIncludeDependsOn] in cases where the depends on needs to be inherited.
     */
    private data class ChildSelection(
        val selection: Selection<*>,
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
        val typeConditions: List<GraphQLUnmodifiedType>,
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

    fun create(): NadelOperation {
        // Though maybe these should throw instead, or this should be a result object
        val selections = operationDefinition.selectionSet.selections.asSequence()
            .map {
                ChildSelection(it, operationType, operationType, NadelIncludeDependsOn.True)
            }

        val state = ParseState()
        val topLevelFields = makeFields(
            state = state,
            depth = 1,
            selections = selections,
        ).toList()

        // Exclude fields replaced during merging so the cached operation does not retain discarded subtrees
        val fieldDirectives = IdentityHashMap<NadelField, List<NadelConditionalDirective>>()
        topLevelFields.forEach { root ->
            dfs(root, { it.children.values.flatten() }) { field ->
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
        selections: Sequence<ChildSelection>,
    ): Sequence<NadelField> {
        if (depth > maxDepthCount) {
            throw NadelParseOperationMaxDepthExceededException(maxDepthCount)
        }

        val deferExecutionFactory = NadelDeferExecutionFactory(variablesDefinitions)

        val selectedFieldsByMergeKey = selections
            .flatMap { selection ->
                getSelectedFields(
                    typeCondition = selection.typeCondition,
                    originalTypeCondition = selection.originalTypeCondition,
                    selection = selection.selection,
                    includeDependsOn = selection.includeDependsOn,
                    deferExecution = null,
                    deferExecutionFactory = deferExecutionFactory,
                )
            }
            .flatMap { selectedField ->
                getFieldsWithDeferFallbacks(selectedField)
            }
            .flatMap { selectedField ->
                getObjectTypeConditions(selectedField.typeConditions)
                    .asSequence()
                    .map { objectTypeCondition ->
                        val signatureKey = NadelFieldSignatureKey.from(
                            schema = schema,
                            objectTypeCondition = objectTypeCondition,
                            field = selectedField.field,
                            variableDefinitions = variablesDefinitions,
                            deferExecution = if (legacyDeferMerging) null else selectedField.deferExecution,
                        )
                        signatureKey to selectedField
                    }
            }
            .groupBy(
                keySelector = { (mergeKey) -> mergeKey },
                valueTransform = { (_, selectedField) -> selectedField },
            )

        return selectedFieldsByMergeKey
            .asSequence()
            .map { (mergeKey, selectedFieldGroup) ->
                makeMergedField(
                    state = state,
                    groupObjectTypeName = mergeKey.objectTypeName,
                    groupFieldAlias = mergeKey.alias,
                    groupFieldName = mergeKey.fieldName,
                    groupArguments = mergeKey.arguments,
                    selectedFieldGroup = selectedFieldGroup,
                    depth = depth,
                )
            }
            .groupBy { it.resultKey }
            .asSequence()
            .flatMap { (key, fields) ->
                if (fields.size == 1) {
                    fields.asSequence()
                } else {
                    fields
                        .groupBy {
                            NadelFieldMergeKey(it)
                        }
                        .asSequence()
                        .map { (_, fields) ->
                            mergeFields(state, fields)
                        }
                }
            }
    }

    private fun getFieldsWithDeferFallbacks(
        selectedField: SelectedField,
    ): Sequence<SelectedField> {
        val execution = selectedField.deferExecution
            ?: return sequenceOf(selectedField)

        val deferredInclude = selectedField.includeDependsOn.and(execution.includeDependsOn)
        val deferredFields = if (deferredInclude != NadelIncludeDependsOn.False) {
            sequenceOf(selectedField.copy(includeDependsOn = deferredInclude))
        } else {
            emptySequence()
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
            emptySequence()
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
        val mergedIncludeCondition = selectedFieldGroup.fold(NadelIncludeDependsOn.False as NadelIncludeDependsOn) { acc, next ->
            acc.or(next.includeDependsOn)
        }

        val deferredExecutionConditions = if (legacyDeferMerging) {
            makeLegacyDeferredExecutionConditions(selectedFieldGroup)
        } else {
            emptyMap()
        }

        val hasChildren = selectedFieldGroup.any {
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
            deferredExecutions = selectedFieldGroup.mapNotNullTo(mutableSetOf()) { it.deferExecution },
            level = depth,
            deferredExecutionConditions = deferredExecutionConditions,
        ).also { field ->
            val directives = ArrayList<NadelConditionalDirective>()
            for (selectedField in selectedFieldGroup) {
                for (directive in selectedField.field.directives) {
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
        val conditions = linkedMapOf<NadelDeferExecution, NadelIncludeDependsOn>()
        for (selectedField in selectedFieldGroup) {
            val execution = selectedField.deferExecution ?: continue
            conditions.merge(execution, selectedField.includeDependsOn) { first, second -> first.or(second) }
        }
        return conditions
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
            selections = selectedFieldGroup
                .asSequence()
                .flatMap { selectedField ->
                    val parentConditions = selectedField.includeDependsOn

                    val originalOutputType = schema.getField(
                        selectedField.originalTypeConditions.last() as GraphQLFieldsContainer,
                        groupFieldName,
                    )!!
                        .type
                        .unwrapAll()

                    selectedField.field.selectionSet.selections.asSequence()
                        .map { childSelection ->
                            ChildSelection(
                                selection = childSelection,
                                typeCondition = outputType,
                                originalTypeCondition = originalOutputType,
                                includeDependsOn = parentConditions,
                            )
                        }
                },
        )
            .groupByTo(
                groupFactory = ::LinkedHashSet,
                keySelector = { it.resultKey },
            )
    }

    private fun getSelectedFields(
        typeCondition: GraphQLUnmodifiedType,
        originalTypeCondition: GraphQLUnmodifiedType,
        selection: Selection<*>,
        includeDependsOn: NadelIncludeDependsOn,
        deferExecution: NadelDeferExecution?,
        deferExecutionFactory: NadelDeferExecutionFactory,
    ): Sequence<SelectedField> {
        return getSelectedFields(
            typeConditions = listOf(typeCondition),
            originalTypeConditions = listOf(originalTypeCondition),
            selection = selection,
            includeDependsOn = includeDependsOn,
            deferExecution = deferExecution,
            deferExecutionFactory = deferExecutionFactory,
        )
    }

    /**
     * Gets all the fields as [SelectedField]
     */
    private fun getSelectedFields(
        typeConditions: List<GraphQLUnmodifiedType>,
        originalTypeConditions: List<GraphQLUnmodifiedType>,
        selection: Selection<*>,
        includeDependsOn: NadelIncludeDependsOn,
        deferExecution: NadelDeferExecution?,
        deferExecutionFactory: NadelDeferExecutionFactory,
    ): Sequence<SelectedField> {
        val selectionIncludeCondition = includeDependsOn.and(getIncludeDependsOn(selection))

        return selection.whenSelection(
            field = { field ->
                sequenceOf(
                    SelectedField(
                        field = field,
                        typeConditions = typeConditions,
                        originalTypeConditions = originalTypeConditions,
                        includeDependsOn = selectionIncludeCondition,
                        deferExecution = deferExecution,
                    ),
                )
            },
            fragmentSpread = { fragmentSpread ->
                val fragmentDefinition = definitionsByName[fragmentSpread.name]?.single() as FragmentDefinition
                val fragmentTypeCondition = schema.getType(fragmentDefinition.typeCondition.name) as GraphQLUnmodifiedType
                val typeConditions = typeConditions + fragmentTypeCondition
                val originalTypeConditions = originalTypeConditions + fragmentTypeCondition
                val deferExecution = fragmentSpread.getDeferExecutionOrNull(typeConditions, deferExecution, deferExecutionFactory) ?: deferExecution

                fragmentDefinition.selectionSet.selections
                    .asSequence()
                    .flatMap { fragmentSelection ->
                        getSelectedFields(
                            typeConditions = typeConditions,
                            originalTypeConditions = originalTypeConditions,
                            selection = fragmentSelection,
                            includeDependsOn = selectionIncludeCondition,
                            deferExecution = deferExecution,
                            deferExecutionFactory = deferExecutionFactory,
                        )
                    }
            },
            inlineFragment = { inlineFragment ->
                val fragmentTypeCondition = inlineFragment.typeCondition
                    ?.let { typeCondition ->
                        schema.getType(typeCondition.name) as GraphQLUnmodifiedType
                    }

                val typeConditions = if (fragmentTypeCondition == null) typeConditions else (typeConditions + fragmentTypeCondition)
                val originalTypeConditions = if (fragmentTypeCondition == null) originalTypeConditions else (originalTypeConditions + fragmentTypeCondition)
                val deferExecution = inlineFragment.getDeferExecutionOrNull(typeConditions, deferExecution, deferExecutionFactory) ?: deferExecution

                inlineFragment.selectionSet.selections
                    .asSequence()
                    .flatMap { fragmentSelection ->
                        getSelectedFields(
                            typeConditions = typeConditions,
                            originalTypeConditions = originalTypeConditions,
                            selection = fragmentSelection,
                            includeDependsOn = selectionIncludeCondition,
                            deferExecution = deferExecution,
                            deferExecutionFactory = deferExecutionFactory,
                        )
                    }
            },
        )
    }

    private fun getObjectTypeConditions(typeCondition: GraphQLUnmodifiedType): List<GraphQLObjectType> {
        return getObjectTypeConditions(listOf(typeCondition))
    }

    private fun getObjectTypeConditions(typeConditions: List<GraphQLUnmodifiedType>): List<GraphQLObjectType> {
        return cache.getObjectTypeConditions(typeConditions) { conditions ->
            val objectTypeConditions = conditions.first().toObjectTypes(schema).toMutableList()
            conditions.asSequence()
                .drop(1)
                .forEach { outputType ->
                    val possibleOutputTypes = cache.getPossibleObjectTypes(outputType) { type ->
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
        if (selectedFields.all { it.originalTypeConditions.size == 1 }) {
            return false
        }

        if (selectedFields.size == 1) {
            val conditions = selectedFields.single().originalTypeConditions
            return getObjectTypeConditions(conditions).size != getObjectTypeConditions(conditions.first()).size
        }

        val unrestrictedType = selectedFields.firstOrNull { it.originalTypeConditions.size == 1 }
            ?.originalTypeConditions?.first()
        if (unrestrictedType != null && selectedFields.all { it.originalTypeConditions.first() == unrestrictedType }) {
            return false
        }

        val originalConditions = selectedFields.mapTo(LinkedHashSet()) { it.originalTypeConditions }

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

        val newChildren = first.children.mapValues { (resultKey, children) ->
            children.mapTo(LinkedHashSet()) { child ->
                mergeFields(
                    state,
                    fields.map { field ->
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
            objectTypeNames = fields.flatMapTo(LinkedHashSet()) { it.objectTypeNames },
            children = newChildren,
        ).also { field ->
            val directives = fields.flatMapTo(ArrayList()) {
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
        return getIncludeDependsOn(variablesDefinitions, selection)
    }
}
