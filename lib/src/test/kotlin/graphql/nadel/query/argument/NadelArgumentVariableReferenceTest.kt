package graphql.nadel.query.argument

import graphql.Scalars.GraphQLBoolean
import graphql.Scalars.GraphQLFloat
import graphql.Scalars.GraphQLID
import graphql.Scalars.GraphQLInt
import graphql.Scalars.GraphQLString
import graphql.language.AstPrinter
import graphql.language.EnumValue as LangEnumValue
import graphql.language.IntValue as LangIntValue
import graphql.language.TypeName
import graphql.language.VariableDefinition
import graphql.schema.Coercing
import graphql.schema.GraphQLEnumType
import graphql.schema.GraphQLScalarType
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NadelArgumentVariableReferenceTest {
    @Test
    fun `materializes enum variables as enum names rather than backing values`() {
        // Given
        val type = GraphQLEnumType.newEnum()
            .name("Status")
            .value("ACTIVE", 17)
            .build()
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("status")
            .type(TypeName("Status"))
            .build()
        val normalized = NadelArgumentVariableReference(
            varName = "status",
            variableDefinition = variableDefinition,
            defaultValue = null,
            sourceLocation = null,
        )

        // When
        val value = normalized.makeExecutable(mapOf("status" to "ACTIVE"), type)

        // Then
        assertNotNull(value)
        assertEquals("Status", value.typeName)
        assertEquals("ACTIVE", assertIs<LangEnumValue>(value.value).name)
    }

    @TestFactory
    fun `rejects invalid enum variable values`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: Any,
        )

        fun execute(testCase: TestCase) {
            // Given
            val type = GraphQLEnumType.newEnum()
                .name("Status")
                .value("ACTIVE", 17)
                .build()
            val variableDefinition = VariableDefinition.newVariableDefinition()
                .name("status")
                .type(TypeName("Status"))
                .build()
            val normalized = NadelArgumentVariableReference(
                varName = "status",
                variableDefinition = variableDefinition,
                defaultValue = null,
                sourceLocation = null,
            )

            // When
            val error = assertFailsWith<IllegalArgumentException> {
                normalized.makeExecutable(mapOf("status" to testCase.input), type)
            }

            // Then
            assertEquals("Invalid enum value", error.message)
        }

        return listOf(
            TestCase(
                name = "unknown enum name",
                input = "UNKNOWN",
            ),
            TestCase(
                name = "backing value instead of enum name",
                input = 17,
            ),
            TestCase(
                name = "boolean",
                input = true,
            ),
            TestCase(
                name = "object",
                input = mapOf("value" to "ACTIVE"),
            ),
            TestCase(
                name = "list",
                input = listOf("ACTIVE"),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `preserves null values for nullable scalar variables`(): List<DynamicTest> {
        fun execute(type: GraphQLScalarType) {
            // Given
            val variableDefinition = VariableDefinition.newVariableDefinition()
                .name("value")
                .type(TypeName(type.name))
                .build()
            val normalized = NadelArgumentVariableReference(
                varName = "value",
                variableDefinition = variableDefinition,
                defaultValue = null,
                sourceLocation = null,
            )

            // When
            val executable = normalized.makeExecutable(mapOf("value" to null), type)

            // Then
            assertNotNull(executable)
            assertEquals(type.name, executable.typeName)
            assertNull(executable.value)
        }

        return listOf(
            GraphQLInt,
            GraphQLFloat,
            GraphQLString,
            GraphQLBoolean,
            GraphQLID,
        ).map { type ->
            DynamicTest.dynamicTest("null ${type.name}") {
                execute(type)
            }
        }
    }

    @Test
    fun `does not invoke schema scalar coercers for built-in variables`() {
        // Given
        val type = GraphQLInt.transform {
            it.coercing(object : Coercing<Any, Any> {})
        }
        val variableDefinition = VariableDefinition.newVariableDefinition()
            .name("value")
            .type(TypeName("Int"))
            .build()
        val normalized = NadelArgumentVariableReference(
            varName = "value",
            variableDefinition = variableDefinition,
            defaultValue = null,
            sourceLocation = null,
        )

        // When
        val executable = normalized.makeExecutable(mapOf("value" to 123), type)

        // Then
        assertNotNull(executable)
        assertEquals("123", AstPrinter.printAst(assertIs<LangIntValue>(executable.value)))
    }
}
