package graphql.nadel.query

import graphql.Scalars.GraphQLID
import graphql.Scalars.GraphQLString
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLEnumType
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull
import graphql.schema.idl.TypeUtil
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class NadelVariableAccumulatorTest {
    @Test
    fun `reuses variables for the same typed field path and argument`() {
        // Given
        val accumulator = NadelVariableAccumulator()
        val path = listOf("Query", "jira", "Jira", "issueByKey")
        val argument = GraphQLArgument.newArgument().name("key").type(GraphQLString).build()

        // When
        val first = accumulator.accumulate(path, argument, "TEST-1")
        val second = accumulator.accumulate(path.toList(), argument, "TEST-1")

        // Then
        assertSame(first, second)
        assertEquals("v0", first.name)
        assertEquals(listOf("v0" to "String"), accumulator.definitions.map { it.name!! to TypeUtil.simplePrint(it.type) })
        assertEquals(mapOf<String, Any?>("v0" to "TEST-1"), accumulator.values)
    }

    @TestFactory
    fun `reuses variables for structurally equal independent types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val makeType: () -> GraphQLInputType,
            val value: Any?,
        )

        fun execute(testCase: TestCase) {
            // Given
            val accumulator = NadelVariableAccumulator()
            val path = listOf("Query", "jira", "Jira", "issueByKey")
            val firstArgument = GraphQLArgument.newArgument().name("input").type(testCase.makeType()).build()
            val secondArgument = GraphQLArgument.newArgument().name("input").type(testCase.makeType()).build()

            // When
            val first = accumulator.accumulate(path, firstArgument, testCase.value)
            val second = accumulator.accumulate(path, secondArgument, testCase.value)

            // Then
            assertNotSame(firstArgument.type, secondArgument.type)
            assertSame(first, second)
            assertEquals(listOf("v0"), accumulator.definitions.map { it.name!! })
            assertEquals(mapOf("v0" to testCase.value), accumulator.values)
        }

        return listOf(
            TestCase(
                name = "scalar",
                makeType = { GraphQLString.transform { it.description("Copy") } },
                value = "TEST-1",
            ),
            TestCase(
                name = "non-null",
                makeType = { GraphQLNonNull.nonNull(GraphQLString) },
                value = "TEST-1",
            ),
            TestCase(
                name = "list",
                makeType = { GraphQLList.list(GraphQLString) },
                value = listOf("TEST-1"),
            ),
            TestCase(
                name = "nested list",
                makeType = { GraphQLList.list(GraphQLList.list(GraphQLString)) },
                value = listOf(listOf("TEST-1")),
            ),
            TestCase(
                name = "non-null list elements",
                makeType = { GraphQLNonNull.nonNull(GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString))) },
                value = listOf("TEST-1"),
            ),
            TestCase(
                name = "enum",
                makeType = { GraphQLEnumType.newEnum().name("Status").value("ACTIVE").build() },
                value = "ACTIVE",
            ),
            TestCase(
                name = "input object",
                makeType = { GraphQLInputObjectType.newInputObject().name("Input").field { it.name("value").type(GraphQLString) }.build() },
                value = mapOf("value" to "TEST-1"),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `different wrapper shapes remain separate`() {
        // Given
        val accumulator = NadelVariableAccumulator()
        val path = listOf("Query", "jira", "Jira", "issueByKey")
        val arguments = listOf(
            GraphQLList.list(GraphQLString),
            GraphQLNonNull.nonNull(GraphQLList.list(GraphQLString)),
            GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString)),
            GraphQLNonNull.nonNull(GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString))),
        ).map { GraphQLArgument.newArgument().name("input").type(it).build() }

        // When
        val references = arguments.map { accumulator.accumulate(path, it, listOf("TEST-1")) }

        // Then
        assertEquals(listOf("v0", "v1", "v2", "v3"), references.map { it.name })
        assertEquals(
            listOf("[String]", "[String]!", "[String!]", "[String!]!"),
            accumulator.definitions.map { TypeUtil.simplePrint(it.type) },
        )
        assertEquals(
            mapOf<String, Any?>(
                "v0" to listOf("TEST-1"),
                "v1" to listOf("TEST-1"),
                "v2" to listOf("TEST-1"),
                "v3" to listOf("TEST-1"),
            ),
            accumulator.values,
        )
    }

    @TestFactory
    fun `does not share variables across different argument contexts`(): List<DynamicTest> {
        val path = listOf("Query", "jira", "Jira", "issueByKey")
        val argument = GraphQLArgument.newArgument().name("key").type(GraphQLString).build()

        data class TestCase(
            val name: String,
            val path: List<String>,
            val argument: GraphQLArgument,
            val value: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val accumulator = NadelVariableAccumulator()

            // When
            val first = accumulator.accumulate(path, argument, "TEST-1")
            val second = accumulator.accumulate(testCase.path, testCase.argument, testCase.value)

            // Then
            assertEquals(listOf("v0", "v1"), listOf(first.name, second.name))
            assertEquals(listOf("v0", "v1"), accumulator.definitions.map { it.name!! })
            assertEquals(mapOf<String, Any?>("v0" to "TEST-1", "v1" to testCase.value), accumulator.values)
        }

        return listOf(
            TestCase(
                name = "different parent response key",
                path = listOf("Query", "otherJira", "Jira", "issueByKey"),
                argument = argument,
                value = "TEST-1",
            ),
            TestCase(
                name = "different parent object type",
                path = listOf("Query", "jira", "OtherJira", "issueByKey"),
                argument = argument,
                value = "TEST-1",
            ),
            TestCase(
                name = "different field response key",
                path = listOf("Query", "jira", "Jira", "otherIssue"),
                argument = argument,
                value = "TEST-1",
            ),
            TestCase(
                name = "different argument name",
                path = path,
                argument = GraphQLArgument.newArgument().name("cloudId").type(GraphQLString).build(),
                value = "TEST-1",
            ),
            TestCase(
                name = "different argument type",
                path = path,
                argument = GraphQLArgument.newArgument().name("key").type(GraphQLID).build(),
                value = "TEST-1",
            ),
            TestCase(
                name = "different argument value",
                path = path,
                argument = argument,
                value = "TEST-2",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `reuses null argument values`() {
        // Given
        val accumulator = NadelVariableAccumulator()
        val path = listOf("Query", "jira", "Jira", "issueByKey")
        val argument = GraphQLArgument.newArgument().name("key").type(GraphQLString).build()

        // When
        val first = accumulator.accumulate(path, argument, null)
        val second = accumulator.accumulate(path, argument, null)

        // Then
        assertSame(first, second)
        assertEquals(listOf("v0"), accumulator.definitions.map { it.name!! })
        assertEquals(mapOf<String, Any?>("v0" to null), accumulator.values)
    }
}
