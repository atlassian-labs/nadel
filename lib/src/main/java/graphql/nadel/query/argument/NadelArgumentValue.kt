package graphql.nadel.query.argument

import graphql.execution.InputMapDefinesTooManyFieldsException
import graphql.language.ArrayValue as LangArrayValue
import graphql.language.NullValue as LangNullValue
import graphql.language.Value as LangValue
import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.unwrapNonNull
import graphql.nadel.engine.util.unwrapOne
import graphql.nadel.engine.util.whenValue
import graphql.nadel.query.argument.NadelArgumentCustomScalarValue.Companion.parseCustomScalar
import graphql.nadel.query.argument.NadelArgumentObjectValue.Companion.validateOneOfFieldCount
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLScalarType
import graphql.schema.GraphQLTypeUtil
import graphql.schema.idl.ScalarInfo

sealed class NadelArgumentValue {
    open fun makeExecutable(
        variables: JsonMap,
        type: GraphQLInputType,
    ): NormalizedInputValue? {
        return NormalizedInputValue(
            GraphQLTypeUtil.simplePrint(type),
            makeExecutableValueWithListCoercion(variables, type),
        )
    }

    /**
     * This handles _value_ conversion for GraphQL Java's [NormalizedInputValue.getValue]
     */
    internal fun makeExecutableValueWithListCoercion(
        variables: JsonMap,
        type: GraphQLInputType,
    ): Any? {
        val unwrappedType = type.unwrapNonNull()
        if (
            unwrappedType is GraphQLList
            && this !is NadelArgumentArrayValue
            && this !is NadelArgumentNullValue
            && this !is NadelArgumentVariableReference
        ) {
            val elementType = unwrappedType.unwrapOne() as GraphQLInputType
            return listOf(makeExecutableValueWithListCoercion(variables, elementType))
        }

        return makeExecutableValue(variables, type)
    }

    /**
     * This handles _value_ conversion for GraphQL Java's [NormalizedInputValue.getValue]
     */
    protected abstract fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any?

    /**
     * This handles _value_ conversion to GraphQL Java's [LangValue] class.
     */
    internal abstract fun toValue(variables: JsonMap): LangValue<*>

    companion object {
        fun fromValue(
            value: LangValue<*>,
            type: GraphQLInputType,
            variableDefinitions: Map<String, VariableDefinition>,
        ): NadelArgumentValue {
            val unwrapNonNull = type.unwrapNonNull()

            // Handle single value arrays
            if (
                unwrapNonNull is GraphQLList
                && value !is LangArrayValue
                && value !is LangNullValue
                && value !is VariableReference
            ) {
                val elementType = unwrapNonNull.unwrapOne() as GraphQLInputType
                return NadelArgumentArrayValue(
                    listOf(
                        fromValue(
                            value = value,
                            type = elementType,
                            variableDefinitions = variableDefinitions,
                        ),
                    ),
                )
            }

            // Handle custom scalars as JSON
            if (
                value !is VariableReference
                && unwrapNonNull is GraphQLScalarType
                && !ScalarInfo.isGraphqlSpecifiedScalar(unwrapNonNull)
            ) {
                return NadelArgumentCustomScalarValue(
                    value = parseCustomScalar(value, variableDefinitions),
                )
            }

            return value.whenValue(
                arrayValue = {
                    val elementType = unwrapNonNull.unwrapOne() as GraphQLInputType

                    NadelArgumentArrayValue(
                        it.values.map { element ->
                            fromValue(element, elementType, variableDefinitions)
                        },
                    )
                },
                booleanValue = {
                    NadelArgumentBooleanValue(value = it.isValue)
                },
                enumValue = {
                    NadelArgumentEnumValue(value = it.name)
                },
                floatValue = {
                    NadelArgumentFloatValue(value = it.value)
                },
                intValue = {
                    NadelArgumentIntValue(value = it.value)
                },
                nullValue = {
                    NadelArgumentNullValue
                },
                objectValue = { objectValue ->
                    val objectType = unwrapNonNull as GraphQLInputObjectType
                    validateOneOfFieldCount(objectType, objectValue.objectFields.size)

                    NadelArgumentObjectValue(
                        fields = objectValue.objectFields.associate { objectField ->
                            val objectFieldDef = objectType.getField(objectField.name)
                                ?: throw InputMapDefinesTooManyFieldsException(objectType, objectField.name)
                            objectField.name to fromValue(
                                value = objectField.value,
                                type = objectFieldDef.type,
                                variableDefinitions = variableDefinitions,
                            )
                        },
                    )
                },
                stringValue = {
                    NadelArgumentStringValue(it.value!!)
                },
                variableReference = {
                    val variableDefinition = variableDefinitions[it.name]!!

                    NadelArgumentVariableReference(
                        varName = it.name,
                        variableDefinition = variableDefinition,
                        defaultValue = variableDefinition.defaultValue
                            ?.let { defaultValue ->
                                fromValue(defaultValue, type, emptyMap())
                            },
                        sourceLocation = it.sourceLocation,
                    )
                },
            )
        }
    }
}
