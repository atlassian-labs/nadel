package graphql.nadel.query.argument

import graphql.execution.InputMapDefinesTooManyFieldsException
import graphql.language.SourceLocation
import graphql.language.Value as LangValue
import graphql.language.VariableDefinition
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.unwrapOne
import graphql.nadel.engine.util.whenType
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLInputType
import graphql.schema.idl.ScalarInfo
import graphql.schema.idl.TypeUtil
import java.math.BigDecimal
import java.math.BigInteger

data class NadelArgumentVariableReference(
    val varName: String,
    val variableDefinition: VariableDefinition,
    val defaultValue: NadelArgumentValue?,
    val sourceLocation: SourceLocation?,
) : NadelArgumentValue() {
    override fun makeExecutable(variables: JsonMap, type: GraphQLInputType): NormalizedInputValue? {
        val value = variables[varName]
        return if (varName in variables) {
            fromVariable(value, type).makeExecutable(variables, type)?.checkNonNullable(variableDefinition)
        } else if (defaultValue == null) {
            NadelArgumentNullValue.makeExecutable(type).checkNonNullable(variableDefinition)
            null
        } else {
            defaultValue.makeExecutable(variables, type)
        }
    }

    internal override fun toValue(variables: JsonMap): LangValue<*> {
        val value = if (varName in variables) {
            fromVariable(variables[varName])
        } else {
            defaultValue ?: NadelArgumentNullValue
        }
        if (value is NadelArgumentNullValue) {
            NormalizedInputValue(
                TypeUtil.simplePrint(variableDefinition.type),
                null,
            ).checkNonNullable(variableDefinition)
        }
        return value.toValue(variables)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return makeExecutable(variables, type)?.checkNonNullable(type)?.value
    }

    private fun fromVariable(
        value: Any?,
        type: GraphQLInputType,
    ): NadelArgumentValue {
        if (value == null) {
            return NadelArgumentNullValue
        }

        return type.whenType(
            listType = { listType ->
                val elementType = listType.unwrapOne() as GraphQLInputType
                val values = if (value is Collection<*>) {
                    value
                } else {
                    listOf(value)
                }
                NadelArgumentArrayValue(
                    value = values.map { element ->
                        fromVariable(element, elementType)
                    },
                )
            },
            nonNull = {
                fromVariable(value, it.unwrapOne() as GraphQLInputType)
            },
            unmodifiedInputType = { namedType ->
                namedType.whenType(
                    scalarType = { scalarType ->
                        if (ScalarInfo.isGraphqlSpecifiedScalar(scalarType)) {
                            parseBulitInScalarValue(value, scalarType, varName)
                        } else {
                            NadelArgumentCustomScalarValue(fromVariable(value))
                        }
                    },
                    enumType = { enumType ->
                        if (value !is String || enumType.getValue(value) == null) {
                            throw IllegalArgumentException("Invalid enum value")
                        }
                        NadelArgumentEnumValue(value)
                    },
                    inputObjectType = { inputObjectType ->
                        NadelArgumentObjectValue(
                            fields = (value as Map<*, *>).entries.associate { (key, value) ->
                                val name = key as String
                                val field = inputObjectType.getField(name)
                                    ?: throw InputMapDefinesTooManyFieldsException(inputObjectType, name)
                                name to fromVariable(value, field.type)
                            },
                        )
                    },
                )
            },
        )
    }

    private fun fromVariable(value: Any?): NadelArgumentValue {
        return when (value) {
            is Map<*, *> -> NadelArgumentObjectValue(
                fields = value.entries.associate { (key, value) ->
                    (key as String) to fromVariable(value)
                },
            )
            is Collection<*> -> NadelArgumentArrayValue(
                value = value.map { element ->
                    fromVariable(element)
                },
            )
            null -> NadelArgumentNullValue
            is String -> NadelArgumentStringValue(value)
            is Boolean -> NadelArgumentBooleanValue(value)
            is Double, is Float -> NadelArgumentFloatValue(
                value = BigDecimal.valueOf((value as Number).toDouble()),
            )
            is Number -> NadelArgumentIntValue(
                value = BigInteger.valueOf(value.toLong()),
            )
            else -> throw IllegalArgumentException()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        return other is NadelArgumentVariableReference && varName == other.varName
    }

    override fun hashCode(): Int {
        return varName.hashCode()
    }
}
