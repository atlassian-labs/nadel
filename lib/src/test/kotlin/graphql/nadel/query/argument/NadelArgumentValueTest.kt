package graphql.nadel.query.argument

import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.ArrayValue as LangArrayValue
import graphql.language.AstPrinter
import graphql.language.NonNullType
import graphql.language.NullValue as LangNullValue
import graphql.language.ObjectField
import graphql.language.ObjectValue as LangObjectValue
import graphql.language.StringValue as LangStringValue
import graphql.language.TypeName
import graphql.language.Value as LangValue
import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.parser.Parser
import graphql.scalars.ExtendedScalars.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class NadelArgumentValueTest {
    @Test
    fun `represents JSON literals using normalized argument values`() {
        // Given
        val literal = LangObjectValue(listOf(
            ObjectField(
                "values",
                LangArrayValue(listOf(LangStringValue("hello"), LangNullValue.of())),
            ),
        ))
        val expected = NadelArgumentObjectValue(mapOf(
            "values" to NadelArgumentArrayValue(listOf(
                NadelArgumentStringValue("hello"),
                NadelArgumentNullValue,
            )),
        ))

        // When
        val normalized = NadelArgumentValue.fromValue(
            value = literal,
            type = Json,
            variableDefinitions = emptyMap(),
        )
        val executable = normalized.makeExecutable(emptyMap(), Json)

        // Then
        assertEquals(expected, assertIs<NadelArgumentCustomScalarValue>(normalized).value)
        assertNotNull(executable)
        assertEquals(AstPrinter.printAst(literal), AstPrinter.printAst(assertIs<LangValue<*>>(executable.value)))
    }

    @Test
    fun `normalizes custom scalar null literals to Kotlin null`() {
        // Given
        val normalized = NadelArgumentValue.fromValue(
            value = LangNullValue.of(),
            type = Json,
            variableDefinitions = emptyMap(),
        )

        // When
        val executable = normalized.makeExecutable(emptyMap(), Json)

        // Then
        assertNotNull(executable)
        assertEquals("JSON", executable.typeName)
        assertNull(executable.value)
        assertIs<LangNullValue>(normalized.toValue(emptyMap()))
    }

    @Test
    fun `retains variable metadata inside JSON literals and resolves defaults`() {
        // Given
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("value")
            .type(TypeName("String"))
            .defaultValue(LangStringValue("default"))
            .build()
        val literal = LangObjectValue(listOf(
            ObjectField("hello", VariableReference("value")),
        ))
        val expected = LangObjectValue(listOf(
            ObjectField("hello", LangStringValue("default")),
        ))

        // When
        val normalized = NadelArgumentValue.fromValue(
            value = literal,
            type = Json,
            variableDefinitions = mapOf("value" to variableDefinition),
        )
        val executable = normalized.makeExecutable(emptyMap(), Json)

        // Then
        val jsonValue = assertIs<NadelArgumentCustomScalarValue>(normalized)
        val objectValue = assertIs<NadelArgumentObjectValue>(jsonValue.value)
        val variable = assertIs<NadelArgumentVariableReference>(objectValue.fields["hello"])
        assertEquals("value", variable.varName)
        assertSame(variableDefinition, variable.variableDefinition)
        assertEquals(NadelArgumentStringValue("default"), variable.defaultValue)
        assertNotNull(executable)
        assertEquals(AstPrinter.printAst(expected), AstPrinter.printAst(assertIs<LangValue<*>>(executable.value)))
    }

    @Test
    fun `resolves JSON variables recursively without replacing explicit null with defaults`() {
        // Given
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("value")
            .type(TypeName("JSON"))
            .defaultValue(LangStringValue("fallback"))
            .build()
        val normalized = NadelArgumentValue.fromValue(
            value = LangObjectValue(listOf(
                ObjectField("hello", VariableReference("value")),
                ObjectField(
                    "nested",
                    LangArrayValue(listOf(VariableReference("value"))),
                ),
            )),
            type = Json,
            variableDefinitions = mapOf("value" to variableDefinition),
        )
        val cases = listOf<Pair<Map<String, Any?>, String>>(
            mapOf("value" to "supplied") to "\"supplied\"",
            mapOf("value" to null) to "null",
            mapOf("value" to mapOf("items" to listOf(1, true, null))) to "{items: [1, true, null]}",
            mapOf("value" to listOf("one", mapOf("two" to 2))) to "[\"one\", {two: 2}]",
            emptyMap<String, Any?>() to "\"fallback\"",
        )

        for ((variables, expectedValue) in cases) {
            // When
            val executable = normalized.makeExecutable(variables, Json)

            // Then
            assertNotNull(executable)
            assertEquals(
                AstPrinter.printAst(Parser.parseValue("{hello: $expectedValue, nested: [$expectedValue]}")),
                AstPrinter.printAst(assertIs<LangValue<*>>(executable.value)),
            )
        }
    }

    @Test
    fun `resolves missing nullable JSON references without defaults to null`() {
        // Given
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("value")
            .type(TypeName("String"))
            .build()
        val normalized = NadelArgumentValue.fromValue(
            value = LangObjectValue(listOf(
                ObjectField("hello", VariableReference("value")),
                ObjectField(
                    "nested",
                    LangArrayValue(listOf(VariableReference("value"))),
                ),
            )),
            type = Json,
            variableDefinitions = mapOf("value" to variableDefinition),
        )

        // When
        val executable = normalized.makeExecutable(emptyMap(), Json)

        // Then
        assertNotNull(executable)
        assertEquals(
            AstPrinter.printAst(Parser.parseValue("{hello: null, nested: [null]}")),
            AstPrinter.printAst(assertIs<LangValue<*>>(executable.value)),
        )
    }

    @Test
    fun `rejects null and missing required variables nested in JSON literals`() {
        // Given
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("value")
            .type(NonNullType(TypeName("String")))
            .build()
        val normalized = NadelArgumentValue.fromValue(
            value = LangObjectValue(listOf(
                ObjectField("hello", VariableReference("value")),
            )),
            type = Json,
            variableDefinitions = mapOf("value" to variableDefinition),
        )

        val expectedError = NonNullableValueCoercedAsNullException(
            variableDefinition,
            "Variable 'value' has coerced Null value for NonNull type 'String!'",
        )

        for (variables in listOf(emptyMap(), mapOf("value" to null))) {
            // When
            val error = assertFailsWith<NonNullableValueCoercedAsNullException> {
                normalized.makeExecutable(variables, Json)
            }

            // Then
            assertEquals(expectedError.toSpecification(), error.toSpecification())
        }
    }
}
