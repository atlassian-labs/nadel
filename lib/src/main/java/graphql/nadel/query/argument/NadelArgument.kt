package graphql.nadel.query.argument

import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.Argument
import graphql.language.ArrayValue as LangArrayValue
import graphql.language.BooleanValue as LangBooleanValue
import graphql.language.FloatValue as LangFloatValue
import graphql.language.IntValue as LangIntValue
import graphql.language.NonNullType
import graphql.language.NullValue as LangNullValue
import graphql.language.ObjectField
import graphql.language.ObjectValue as LangObjectValue
import graphql.language.StringValue as LangStringValue
import graphql.language.Value as LangValue
import graphql.language.VariableDefinition
import graphql.nadel.engine.util.whenType
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLInputObjectField
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLType
import graphql.schema.GraphQLUnmodifiedType
import graphql.schema.InputValueWithState
import graphql.schema.idl.TypeUtil
import java.math.BigDecimal
import java.math.BigInteger

data class NadelArgument(
    val name: String,
    val argumentDef: NadelArgumentDefinition,
    val value: NadelArgumentValue,
) {
    fun makeExecutable(
        variables: Map<String, Any?>,
    ): NormalizedInputValue? {
        return value.makeExecutable(variables, argumentDef.type)?.checkNonNullable(argumentDef.value)
    }

    companion object {
        fun from(
            argument: Argument,
            argumentDef: GraphQLArgument,
            variablesDefinitions: Map<String, VariableDefinition>,
        ): NadelArgument {
            return NadelArgument(
                name = argument.name,
                argumentDef = NadelArgumentDefinition(argumentDef),
                value = NadelArgumentValue.fromValue(
                    value = argument.value,
                    type = argumentDef.type,
                    variableDefinitions = variablesDefinitions,
                ),
            )
        }
    }
}

/**
 * Retains the original argument while comparing definitions by name and structural type instead of object identity.
 */
class NadelArgumentDefinition(
    val value: GraphQLArgument,
) {
    val name: String
        get() = value.name
    val type: GraphQLInputType
        get() = value.type
    val defaultValue: InputValueWithState
        get() = value.argumentDefaultValue

    private fun equals(first: GraphQLType, second: GraphQLType): Boolean {
        if (first === second) {
            return true
        }

        return first.whenType(
            listType = {
                second is GraphQLList && equals(it.wrappedType, second.wrappedType)
            },
            nonNull = {
                second is GraphQLNonNull && equals(it.wrappedType, second.wrappedType)
            },
            unmodifiedType = {
                second is GraphQLUnmodifiedType && it.name == second.name
            },
        )
    }

    private fun hashCode(type: GraphQLType): Int {
        return type.whenType(
            listType = {
                31 * hashCode(it.wrappedType) + '['.code
            },
            nonNull = {
                31 * hashCode(it.wrappedType) + '!'.code
            },
            unmodifiedType = {
                it.name.hashCode()
            },
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other !is NadelArgumentDefinition) {
            return false
        }

        return name == other.name && equals(type, other.type)
    }

    override fun hashCode(): Int {
        return 31 * name.hashCode() + hashCode(type)
    }
}

fun InputValueWithState.toValue(): LangValue<*>? {
    return if (isSet) {
        if (isLiteral) {
            value as LangValue<*>
        } else {
            toValue(value)
        }
    } else {
        null
    }
}

fun toValue(value: Any?): LangValue<*> {
    return when (value) {
        is Map<*, *> -> LangObjectValue(
            value.map { (key, value) ->
                ObjectField((key as String), toValue(value))
            },
        )
        is Collection<*> -> LangArrayValue(
            value.map { element ->
                toValue(element)
            },
        )
        null -> LangNullValue.of()
        is String -> LangStringValue(value)
        is Boolean -> LangBooleanValue(value)
        is Double, is Float -> LangFloatValue(
            BigDecimal.valueOf((value as Number).toDouble()),
        )
        is Number -> LangIntValue(
            BigInteger.valueOf(value.toLong()),
        )
        else -> throw IllegalArgumentException()
    }
}

fun NormalizedInputValue.checkNonNullable(ref: GraphQLArgument): NormalizedInputValue {
    if (value == null && ref.type is GraphQLNonNull) {
        throw NonNullableValueCoercedAsNullException(ref)
    }
    return this
}

fun NormalizedInputValue.checkNonNullable(ref: GraphQLInputObjectField): NormalizedInputValue {
    if (value == null && ref.type is GraphQLNonNull) {
        throw NonNullableValueCoercedAsNullException(ref)
    }
    return this
}

fun NormalizedInputValue.checkNonNullable(ref: GraphQLType): NormalizedInputValue {
    if (value == null && ref is GraphQLNonNull) {
        throw NonNullableValueCoercedAsNullException(ref)
    }
    return this
}

fun NormalizedInputValue.checkNonNullable(ref: VariableDefinition): NormalizedInputValue {
    if (value == null && ref.type is NonNullType) {
        val varName = ref.name
        val type = TypeUtil.simplePrint(ref.type)
        val causeMessage = "Variable '$varName' has coerced Null value for NonNull type '${type}'"
        throw NonNullableValueCoercedAsNullException(ref, causeMessage)
    }

    return this
}
