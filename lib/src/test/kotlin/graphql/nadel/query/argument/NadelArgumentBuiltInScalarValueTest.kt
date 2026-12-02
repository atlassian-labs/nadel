package graphql.nadel.query.argument

import graphql.ErrorType
import graphql.Scalars.GraphQLBoolean
import graphql.Scalars.GraphQLFloat
import graphql.Scalars.GraphQLID
import graphql.Scalars.GraphQLInt
import graphql.Scalars.GraphQLString
import graphql.language.AstPrinter
import graphql.language.BooleanValue as LangBooleanValue
import graphql.language.FloatValue as LangFloatValue
import graphql.language.IntValue as LangIntValue
import graphql.language.StringValue as LangStringValue
import graphql.language.Value as LangValue
import graphql.schema.CoercingParseValueException
import graphql.schema.GraphQLScalarType
import graphql.schema.idl.ScalarInfo
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NadelArgumentBuiltInScalarValueTest {
    @Test
    fun `GraphQL Java built-in scalars match the expected set`() {
        // Given
        val expected = setOf(
            GraphQLInt.name,
            GraphQLFloat.name,
            GraphQLString.name,
            GraphQLBoolean.name,
            GraphQLID.name,
        )

        // When
        val actual = ScalarInfo.GRAPHQL_SPECIFICATION_SCALARS.map { it.name }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @TestFactory
    fun `coerces valid built-in scalar values`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val type: GraphQLScalarType,
            val input: Any,
            val expected: LangValue<*>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val varName = "value"

            // When
            val value = parseBulitInScalarValue(testCase.input, testCase.type, varName)

            // Then
            assertEquals(
                AstPrinter.printAst(testCase.expected),
                AstPrinter.printAst(value.toValue(emptyMap())),
            )
        }

        return listOf(
            TestCase(
                name = "minimum Int",
                type = GraphQLInt,
                input = Int.MIN_VALUE,
                expected = LangIntValue(Int.MIN_VALUE.toBigInteger()),
            ),
            TestCase(
                name = "maximum Int",
                type = GraphQLInt,
                input = Int.MAX_VALUE,
                expected = LangIntValue(Int.MAX_VALUE.toBigInteger()),
            ),
            TestCase(
                name = "byte Int",
                type = GraphQLInt,
                input = 1.toByte(),
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "short Int",
                type = GraphQLInt,
                input = 1.toShort(),
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "long Int",
                type = GraphQLInt,
                input = 1L,
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "big integer Int",
                type = GraphQLInt,
                input = BigInteger.ONE,
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "integral decimal Int",
                type = GraphQLInt,
                input = BigDecimal("1.00"),
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "integral double Int",
                type = GraphQLInt,
                input = 1.0,
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "integral float Int",
                type = GraphQLInt,
                input = 1.0f,
                expected = LangIntValue(BigInteger.ONE),
            ),
            TestCase(
                name = "integer Float",
                type = GraphQLFloat,
                input = 1,
                expected = LangFloatValue(BigDecimal("1.0")),
            ),
            TestCase(
                name = "big integer Float",
                type = GraphQLFloat,
                input = BigInteger.TEN,
                expected = LangFloatValue(BigDecimal("10.0")),
            ),
            TestCase(
                name = "decimal Float",
                type = GraphQLFloat,
                input = BigDecimal("1.25"),
                expected = LangFloatValue(BigDecimal("1.25")),
            ),
            TestCase(
                name = "double Float",
                type = GraphQLFloat,
                input = 1.25,
                expected = LangFloatValue(BigDecimal("1.25")),
            ),
            TestCase(
                name = "single precision Float",
                type = GraphQLFloat,
                input = 1.25f,
                expected = LangFloatValue(BigDecimal("1.25")),
            ),
            TestCase(
                name = "minimum positive Float",
                type = GraphQLFloat,
                input = Double.MIN_VALUE,
                expected = LangFloatValue(BigDecimal.valueOf(Double.MIN_VALUE)),
            ),
            TestCase(
                name = "maximum Float",
                type = GraphQLFloat,
                input = Double.MAX_VALUE,
                expected = LangFloatValue(BigDecimal.valueOf(Double.MAX_VALUE)),
            ),
            TestCase(
                name = "empty String",
                type = GraphQLString,
                input = "",
                expected = LangStringValue(""),
            ),
            TestCase(
                name = "String",
                type = GraphQLString,
                input = "hello",
                expected = LangStringValue("hello"),
            ),
            TestCase(
                name = "Unicode String",
                type = GraphQLString,
                input = "\uD83D\uDE00",
                expected = LangStringValue("\uD83D\uDE00"),
            ),
            TestCase(
                name = "true Boolean",
                type = GraphQLBoolean,
                input = true,
                expected = LangBooleanValue(true),
            ),
            TestCase(
                name = "false Boolean",
                type = GraphQLBoolean,
                input = false,
                expected = LangBooleanValue(false),
            ),
            TestCase(
                name = "string ID",
                type = GraphQLID,
                input = "abc",
                expected = LangStringValue("abc"),
            ),
            TestCase(
                name = "empty ID",
                type = GraphQLID,
                input = "",
                expected = LangStringValue(""),
            ),
            TestCase(
                name = "integer ID",
                type = GraphQLID,
                input = 123,
                expected = LangStringValue("123"),
            ),
            TestCase(
                name = "negative ID",
                type = GraphQLID,
                input = -4,
                expected = LangStringValue("-4"),
            ),
            TestCase(
                name = "long ID",
                type = GraphQLID,
                input = Long.MAX_VALUE,
                expected = LangStringValue("9223372036854775807"),
            ),
            TestCase(
                name = "big integer ID",
                type = GraphQLID,
                input = BigInteger("123456789012345678901234567890"),
                expected = LangStringValue("123456789012345678901234567890"),
            ),
            TestCase(
                name = "integral decimal ID",
                type = GraphQLID,
                input = BigDecimal("4.00"),
                expected = LangStringValue("4"),
            ),
            TestCase(
                name = "integral double ID",
                type = GraphQLID,
                input = 4.0,
                expected = LangStringValue("4"),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `rejects invalid built-in scalar values`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val type: GraphQLScalarType,
            val input: Any,
        )

        fun execute(testCase: TestCase) {
            // Given
            val varName = "value"

            // When
            val error = assertFailsWith<CoercingParseValueException> {
                parseBulitInScalarValue(testCase.input, testCase.type, varName)
            }

            // Then
            assertEquals("Variable 'value' has an invalid value for scalar '${testCase.type.name}'", error.message)
            assertEquals(ErrorType.ValidationError, error.errorType)
        }

        return listOf(
            TestCase(
                name = "string Int",
                type = GraphQLInt,
                input = "123",
            ),
            TestCase(
                name = "boolean Int",
                type = GraphQLInt,
                input = true,
            ),
            TestCase(
                name = "fractional double Int",
                type = GraphQLInt,
                input = 1.5,
            ),
            TestCase(
                name = "fractional decimal Int",
                type = GraphQLInt,
                input = BigDecimal("1.0000000000000000001"),
            ),
            TestCase(
                name = "positive overflow Int",
                type = GraphQLInt,
                input = 2147483648L,
            ),
            TestCase(
                name = "negative overflow Int",
                type = GraphQLInt,
                input = -2147483649L,
            ),
            TestCase(
                name = "big integer overflow Int",
                type = GraphQLInt,
                input = BigInteger.ONE.shiftLeft(128),
            ),
            TestCase(
                name = "non-finite Int",
                type = GraphQLInt,
                input = Double.NaN,
            ),
            TestCase(
                name = "object Int",
                type = GraphQLInt,
                input = mapOf("value" to 1),
            ),
            TestCase(
                name = "list Int",
                type = GraphQLInt,
                input = listOf(1),
            ),
            TestCase(
                name = "string Float",
                type = GraphQLFloat,
                input = "1.25",
            ),
            TestCase(
                name = "boolean Float",
                type = GraphQLFloat,
                input = true,
            ),
            TestCase(
                name = "NaN Float",
                type = GraphQLFloat,
                input = Double.NaN,
            ),
            TestCase(
                name = "positive infinity Float",
                type = GraphQLFloat,
                input = Double.POSITIVE_INFINITY,
            ),
            TestCase(
                name = "negative infinity Float",
                type = GraphQLFloat,
                input = Double.NEGATIVE_INFINITY,
            ),
            TestCase(
                name = "single precision infinity Float",
                type = GraphQLFloat,
                input = Float.POSITIVE_INFINITY,
            ),
            TestCase(
                name = "decimal overflow Float",
                type = GraphQLFloat,
                input = BigDecimal("1e10000"),
            ),
            TestCase(
                name = "decimal underflow Float",
                type = GraphQLFloat,
                input = BigDecimal("1e-10000"),
            ),
            TestCase(
                name = "big integer overflow Float",
                type = GraphQLFloat,
                input = BigInteger.TEN.pow(400),
            ),
            TestCase(
                name = "object Float",
                type = GraphQLFloat,
                input = mapOf("value" to 1),
            ),
            TestCase(
                name = "integer String",
                type = GraphQLString,
                input = 123,
            ),
            TestCase(
                name = "boolean String",
                type = GraphQLString,
                input = true,
            ),
            TestCase(
                name = "character String",
                type = GraphQLString,
                input = 'a',
            ),
            TestCase(
                name = "unpaired high surrogate String",
                type = GraphQLString,
                input = "\uD800",
            ),
            TestCase(
                name = "unpaired low surrogate String",
                type = GraphQLString,
                input = "\uDC00",
            ),
            TestCase(
                name = "integer Boolean",
                type = GraphQLBoolean,
                input = 1,
            ),
            TestCase(
                name = "zero Boolean",
                type = GraphQLBoolean,
                input = 0,
            ),
            TestCase(
                name = "string Boolean",
                type = GraphQLBoolean,
                input = "true",
            ),
            TestCase(
                name = "object Boolean",
                type = GraphQLBoolean,
                input = mapOf("value" to true),
            ),
            TestCase(
                name = "boolean ID",
                type = GraphQLID,
                input = true,
            ),
            TestCase(
                name = "fractional double ID",
                type = GraphQLID,
                input = 4.5,
            ),
            TestCase(
                name = "fractional decimal ID",
                type = GraphQLID,
                input = BigDecimal("4.0000000000000000001"),
            ),
            TestCase(
                name = "NaN ID",
                type = GraphQLID,
                input = Double.NaN,
            ),
            TestCase(
                name = "infinity ID",
                type = GraphQLID,
                input = Double.POSITIVE_INFINITY,
            ),
            TestCase(
                name = "object ID",
                type = GraphQLID,
                input = mapOf("value" to 1),
            ),
            TestCase(
                name = "list ID",
                type = GraphQLID,
                input = listOf(1),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `reports the supplied variable name in coercion errors`() {
        // Given
        val varName = "count"

        // When
        val error = assertFailsWith<CoercingParseValueException> {
            parseBulitInScalarValue("invalid", GraphQLInt, varName)
        }

        // Then
        assertEquals("Variable 'count' has an invalid value for scalar 'Int'", error.message)
    }
}
