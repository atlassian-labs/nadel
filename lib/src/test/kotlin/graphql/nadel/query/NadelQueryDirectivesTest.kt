package graphql.nadel.query

import graphql.GraphQLContext
import graphql.execution.RawVariables
import graphql.execution.ValuesResolver
import graphql.language.Field
import graphql.language.OperationDefinition
import graphql.parser.Parser
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class NadelQueryDirectivesTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        "directive @tag(value: String! = \"schema\") repeatable on FIELD type Query { echo: String }",
    )
    private val definition = Parser.parse(
        "query(\$label: String = \"default\") { echo @tag(value: \$label) @tag }",
    ).getDefinitionsOfType(OperationDefinition::class.java).single()
    private val field = definition.selectionSet.getSelectionsOfType(Field::class.java).single()
    private val context = GraphQLContext.getDefault()

    @TestFactory
    @Suppress("DEPRECATION")
    fun `directive getters resolve defaults and variables and reuse cached applied directives`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val variables: Map<String, String>,
            val expected: List<String>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val directives = directives(testCase.variables)

            // When
            val applied = directives.getImmediateAppliedDirective("tag").map { it.getArgument("value")!!.getValue<String>() }
            val legacy = directives.getImmediateDirective("tag").map { assertNotNull(it.getArgument("value")).argumentValue.value }

            // Then
            assertEquals(testCase.expected, applied)
            assertEquals(testCase.expected, legacy)
            assertSame(directives.immediateAppliedDirectivesByName, directives.immediateAppliedDirectivesByName)
            assertEquals(emptyList(), directives.getImmediateAppliedDirective("absent"))
            assertEquals(emptyList(), directives.getImmediateDirective("absent"))
        }

        return listOf(
            TestCase(
                name = "variable and schema defaults",
                variables = emptyMap(),
                expected = listOf("default", "schema"),
            ),
            TestCase(
                name = "supplied variable and schema default",
                variables = mapOf("label" to "supplied"),
                expected = listOf("supplied", "schema"),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun `directive provenance getters explicitly reject unsupported metadata`() {
        // Given
        val directives = directives(emptyMap())

        // When
        val applied = assertFailsWith<UnsupportedOperationException> { directives.immediateAppliedDirectivesByField }
        val original = assertFailsWith<UnsupportedOperationException> { directives.immediateDirectivesByField }
        val normalized = assertFailsWith<UnsupportedOperationException> { directives.normalizedInputValueByImmediateAppliedDirectives }

        // Then
        assertEquals("Original AST fields are not retained", applied.message)
        assertEquals("Original AST fields are not retained", original.message)
        assertEquals("Normalized directive arguments are not supported", normalized.message)
    }

    private fun directives(variables: Map<String, Any?>): NadelQueryDirectives {
        val coerced = ValuesResolver.coerceVariableValues(
            schema, definition.variableDefinitions, RawVariables.of(variables), context, Locale.ROOT,
        )
        return NadelQueryDirectives(field.directives, schema, coerced, context, Locale.ROOT)
    }
}
