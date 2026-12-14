package graphql.nadel.query

import graphql.Scalars.GraphQLID
import graphql.Scalars.GraphQLString
import graphql.schema.GraphQLArgument
import graphql.schema.idl.TypeUtil
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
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
    fun `does not share variables across different argument contexts`(): List<DynamicTest> {
        val path = listOf("Query", "jira", "Jira", "issueByKey")
        val argument = GraphQLArgument.newArgument().name("key").type(GraphQLString).build()

        data class TestCase(
            val name: String,
            val path: List<String>,
            val argument: GraphQLArgument,
            val value: String,
        )

        return listOf(
            TestCase("different parent response key", listOf("Query", "otherJira", "Jira", "issueByKey"), argument, "TEST-1"),
            TestCase("different parent object type", listOf("Query", "jira", "OtherJira", "issueByKey"), argument, "TEST-1"),
            TestCase("different field response key", listOf("Query", "jira", "Jira", "otherIssue"), argument, "TEST-1"),
            TestCase("different argument name", path, GraphQLArgument.newArgument().name("cloudId").type(GraphQLString).build(), "TEST-1"),
            TestCase("different argument type", path, GraphQLArgument.newArgument().name("key").type(GraphQLID).build(), "TEST-1"),
            TestCase("different argument value", path, argument, "TEST-2"),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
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
