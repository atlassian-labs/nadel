package graphql.nadel.query

import graphql.Directives.DeferDirective
import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.Argument
import graphql.language.Directive
import graphql.language.Document
import graphql.language.Field
import graphql.language.InlineFragment.newInlineFragment
import graphql.language.OperationDefinition.Operation
import graphql.language.OperationDefinition.newOperationDefinition
import graphql.language.Selection
import graphql.language.SelectionSet
import graphql.language.StringValue
import graphql.language.TypeName
import graphql.language.Value
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.getField
import graphql.nadel.engine.util.getType
import graphql.nadel.engine.util.toObjectTypes
import graphql.nadel.engine.util.unwrapAll
import graphql.nadel.engine.util.whenType
import graphql.nadel.engine.util.whenValue
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.NormalizedInputValue
import graphql.normalized.incremental.NormalizedDeferredExecution
import graphql.schema.GraphQLFieldsContainer
import graphql.schema.GraphQLSchema
import graphql.schema.GraphQLUnmodifiedType

fun compileToDocument(
    schema: GraphQLSchema,
    operationName: String?,
    fields: List<ExecutableNormalizedField>,
    operationKind: Operation,
    forcePrintBareFields: Set<ExecutableNormalizedField> = emptySet(),
): Pair<Document, JsonMap> {
    val variableAccumulator = NadelVariableAccumulator()

    return Document(
        listOf(
            newOperationDefinition()
                .operation(operationKind)
                .name(operationName)
                .selectionSet(
                    compile(
                        schema = schema,
                        selectedOnType = operationKind.getType(schema),
                        path = emptyList(),
                        fields = fields,
                        variableAccumulator = variableAccumulator,
                        forcePrintBareFields = forcePrintBareFields,
                    ),
                )
                .variableDefinitions(variableAccumulator.definitions)
                .build()
        )
    ) to variableAccumulator.values
}

private data class NadelTypeFragmentKey(
    val typeCondition: String?,
    val deferExecution: NormalizedDeferredExecution?,
)

private fun compile(
    schema: GraphQLSchema,
    selectedOnType: GraphQLUnmodifiedType,
    path: List<String>,
    fields: List<ExecutableNormalizedField>,
    variableAccumulator: NadelVariableAccumulator,
    forcePrintBareFields: Set<ExecutableNormalizedField>,
): SelectionSet {
    val selections = mutableListOf<Selection<*>>()
    val typeFragments = mutableMapOf<NadelTypeFragmentKey, MutableList<Selection<*>>>()

    fields.forEach { field ->
        val requiresTypeCondition = field !in forcePrintBareFields && requiresTypeCondition(schema, selectedOnType, field)

        if (requiresTypeCondition) {
            field.objectTypeNames
                .asSequence()
                .filter { objectTypeName ->
                    isPossibleSelection(schema, selectedOnType, objectTypeName)
                }
                .forEach { objectTypeName ->
                    val compiledField = compile(
                        schema = schema,
                        selectedOnType = schema.getObjectType(objectTypeName),
                        path = path,
                        field = field,
                        variableAccumulator = variableAccumulator,
                        forcePrintBareFields = forcePrintBareFields,
                    )

                    if (field.deferredExecutions.isNotEmpty()) {
                        field.deferredExecutions.forEach { deferredExecution ->
                            if (deferredExecution.possibleTypes.any { it.name == objectTypeName }) {
                                typeFragments.computeIfAbsent(NadelTypeFragmentKey(objectTypeName, deferredExecution)) {
                                    mutableListOf()
                                }.add(compiledField)
                            }
                        }
                    } else {
                        typeFragments
                            .computeIfAbsent(NadelTypeFragmentKey(objectTypeName, null)) {
                                mutableListOf()
                            }
                            .add(compiledField)
                    }
                }
        } else {
            val compiledField = compile(
                schema = schema,
                selectedOnType = selectedOnType,
                path = path,
                field = field,
                variableAccumulator = variableAccumulator,
                forcePrintBareFields = forcePrintBareFields,
            )
            if (field.deferredExecutions.isNotEmpty()) {
                field.deferredExecutions.forEach {
                    typeFragments.computeIfAbsent(NadelTypeFragmentKey(null, it)) {
                        mutableListOf()
                    }.add(compiledField)
                }
            } else {
                selections.add(compiledField)
            }
        }
    }

    typeFragments.forEach { (key, fragmentSelections) ->
        val typeCondition = key.typeCondition
        val directives = if (key.deferExecution == null) {
            emptyList()
        } else {
            listOf(
                Directive.newDirective()
                    .name(DeferDirective.name)
                    .also { builder ->
                        val label = key.deferExecution.label
                        if (label != null) {
                            builder.argument(Argument("label", StringValue(label)))
                        }
                    }
                    .build()
            )
        }
        selections.add(
            newInlineFragment()
                .also { builder ->
                    if (typeCondition != null) {
                        builder.typeCondition(TypeName(typeCondition))
                    }
                }
                .selectionSet(SelectionSet(fragmentSelections))
                .directives(directives)
                .build()
        )
    }

    return SelectionSet(selections)
}

private fun compile(
    schema: GraphQLSchema,
    selectedOnType: GraphQLUnmodifiedType,
    path: List<String>,
    field: ExecutableNormalizedField,
    variableAccumulator: NadelVariableAccumulator,
    forcePrintBareFields: Set<ExecutableNormalizedField>,
): Field {
    val fieldPath = path + selectedOnType.name + field.resultKey
    val selectionSet = if (field.children.isNotEmpty()) {
        val selectedOnType = schema.getField(selectedOnType as GraphQLFieldsContainer, field.name)!!.type.unwrapAll()
        compile(
            schema = schema,
            selectedOnType = selectedOnType,
            path = fieldPath,
            fields = field.children,
            variableAccumulator = variableAccumulator,
            forcePrintBareFields = forcePrintBareFields,
        )
    } else {
        null
    }

    val arguments = if (field.normalizedArguments.isNotEmpty()) {
        schema.getField(selectedOnType as GraphQLFieldsContainer, field.name)!!.arguments.orEmpty()
            .mapNotNull { argumentDef ->
                val argumentName = argumentDef.name
                if (argumentName in field.normalizedArguments) {
                    val normalizedValue = field.normalizedArguments[argumentName]?.value
                    val reference = variableAccumulator.accumulate(fieldPath, argumentDef, untangleNormalizedArgumentValue(normalizedValue))
                    Argument(argumentName, reference)
                } else {
                    null
                }
            }
    } else {
        emptyList()
    }

    return Field.newField()
        .name(field.name)
        .alias(field.alias)
        .selectionSet(selectionSet)
        .arguments(arguments)
        .build()
}

private fun untangleNormalizedArgumentValue(normalizedValue: Any?): Any? {
    return when (normalizedValue) {
        null -> null
        is Map<*, *> -> normalizedValue.mapValues { (_, value) ->
            untangleNormalizedArgumentValue(value)
        }
        is List<*> -> normalizedValue.map {
            untangleNormalizedArgumentValue(it)
        }
        is Value<*> -> normalizedValue.whenValue(
            arrayValue = {
                untangleNormalizedArgumentValue(it.values)
            },
            booleanValue = {
                it.isValue
            },
            enumValue = {
                it.name
            },
            floatValue = {
                it.value
            },
            intValue = {
                it.value
            },
            nullValue = {
                null
            },
            objectValue = {
                it.objectFields.associate { objectField ->
                    objectField.name to untangleNormalizedArgumentValue(objectField.value)
                }
            },
            stringValue = {
                it.value
            },
            variableReference = {
                throw UnsupportedOperationException()
            },
        )
        is NormalizedInputValue -> untangleNormalizedArgumentValue(normalizedValue.value)
        else -> normalizedValue
    }
}

private fun isPossibleSelection(
    schema: GraphQLSchema,
    selectedOnType: GraphQLUnmodifiedType,
    objectTypeName: String,
): Boolean {
    return selectedOnType.toObjectTypes(schema).any { it.name == objectTypeName }
}

private fun requiresTypeCondition(
    schema: GraphQLSchema,
    selectedOnType: GraphQLUnmodifiedType,
    field: ExecutableNormalizedField,
): Boolean {
    // If any of the types aren't selected, then type condition is required
    if (selectedOnType.toObjectTypes(schema).any { it.name !in field.objectTypeNames }) {
        return true
    }

    if (selectedOnType is GraphQLFieldsContainer && field.normalizedArguments.isNotEmpty()) {
        val fieldDefinition = schema.getField(selectedOnType, field.name)
        if (field.normalizedArguments.keys.any { fieldDefinition?.getArgument(it) == null }) {
            return true
        }
    }

    return selectedOnType.whenType(
        enumType = { enumType ->
            true
        },
        inputObjectType = { inputObjectType ->
            true
        },
        interfaceType = { interfaceType ->
            schema.getField(interfaceType, field.name) == null
        },
        objectType = { objectType ->
            schema.getField(objectType, field.name) == null
        },
        scalarType = { scalarType ->
            true
        },
        unionType = { unionType ->
            field.name != TypeNameMetaFieldDef.name
        },
    )
}
