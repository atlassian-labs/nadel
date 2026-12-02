package graphql.nadel.query.argument

import graphql.Scalars.GraphQLBoolean
import graphql.Scalars.GraphQLFloat
import graphql.Scalars.GraphQLID
import graphql.Scalars.GraphQLInt
import graphql.Scalars.GraphQLString
import graphql.schema.CoercingParseValueException
import graphql.schema.GraphQLScalarType
import java.math.BigDecimal
import java.math.BigInteger

internal fun parseBulitInScalarValue(value: Any, type: GraphQLScalarType, varName: String): NadelArgumentValue {
    return when (type.name) {
        GraphQLInt.name -> {
            val number = parseNumber(value, type, varName)
            val integer = try {
                number.intValueExact()
            } catch (_: ArithmeticException) {
                throw invalidScalarValue(type, varName)
            }
            NadelArgumentIntValue(integer.toBigInteger())
        }
        GraphQLFloat.name -> {
            val number = parseNumber(value, type, varName)
            val doubleValue = number.toDouble()
            if (!doubleValue.isFinite() || (doubleValue == 0.0 && number.signum() != 0)) {
                throw invalidScalarValue(type, varName)
            }
            NadelArgumentFloatValue(BigDecimal.valueOf(doubleValue))
        }
        GraphQLString.name -> {
            if (value !is String) {
                throw invalidScalarValue(type, varName)
            }
            if (!isValidString(value)) {
                throw invalidScalarValue(type, varName)
            }
            NadelArgumentStringValue(value)
        }
        GraphQLBoolean.name -> {
            if (value !is Boolean) {
                throw invalidScalarValue(type, varName)
            }
            NadelArgumentBooleanValue(value)
        }
        GraphQLID.name -> {
            val id = if (value is String) {
                value
            } else {
                val number = parseNumber(value, type, varName)
                val integer = try {
                    number.toBigIntegerExact()
                } catch (_: ArithmeticException) {
                    throw invalidScalarValue(type, varName)
                }
                integer.toString()
            }
            NadelArgumentStringValue(id)
        }
        else -> error("Not a built-in scalar: ${type.name}")
    }
}

private fun parseNumber(value: Any, type: GraphQLScalarType, varName: String): BigDecimal {
    if (value !is Number) {
        throw invalidScalarValue(type, varName)
    }
    return try {
        when (value) {
            is BigDecimal -> value
            is BigInteger -> value.toBigDecimal()
            is Double, is Float -> BigDecimal(value.toDouble())
            else -> value.toString().toBigDecimal()
        }
    } catch (_: NumberFormatException) {
        throw invalidScalarValue(type, varName)
    }
}

private fun isValidString(value: String): Boolean {
    return value.codePoints().noneMatch {
        it in Character.MIN_SURROGATE.code..Character.MAX_SURROGATE.code
    }
}

private fun invalidScalarValue(type: GraphQLScalarType, varName: String): CoercingParseValueException {
    return CoercingParseValueException("Variable '$varName' has an invalid value for scalar '${type.name}'")
}
