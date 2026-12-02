package graphql.nadel.query

import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame

class NadelOperationCacheKeyTest {
    private val schema = SchemaGenerator.createdMockedSchema("type Query { node: Node } type Node { id: ID }")
    private val query = "query First { node { id } } query Second { node { __typename } }"
    private val key = NadelOperationCacheKey(schema, query, "First", deferSupport = false)

    @TestFactory
    fun `all normalization inputs distinguish operation cache keys`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelOperationCacheKey,
        )

        fun execute(testCase: TestCase) {
            // Given
            val values = hashMapOf(key to "original")

            // When
            values[testCase.input] = "different"

            // Then
            assertNotEquals(key, testCase.input)
            assertEquals(2, values.size)
            assertEquals("original", values[key])
            assertEquals("different", values[testCase.input])
        }

        return listOf(
            TestCase(name = "schema identity", input = key.copy(schema = schema.transform { })),
            TestCase(name = "query text", input = key.copy(query = "query First { node { __typename } } query Second { node { id } }")),
            TestCase(name = "selected operation", input = key.copy(operationName = "Second")),
            TestCase(name = "defer support", input = key.copy(deferSupport = true)),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `equal query contents reuse a cache key regardless of string identity`() {
        // Given
        val other = key.copy(query = String(query.toCharArray()))

        // When
        val result = hashMapOf(key to "cached")[other]

        // Then
        assertNotSame(key.query, other.query)
        assertEquals(key, other)
        assertEquals(key.hashCode(), other.hashCode())
        assertEquals("cached", result)
    }

    @Test
    fun `an omitted operation name is a supported and distinct key input`() {
        // Given
        val singleOperation = "query Only { node { id } }"
        val inferred = key.copy(query = singleOperation, operationName = null)
        val named = inferred.copy(operationName = "Only")

        // When
        val copy = inferred.copy()

        // Then
        assertEquals(inferred, copy)
        assertEquals(inferred.hashCode(), copy.hashCode())
        assertNotEquals(inferred, named)
    }
}
