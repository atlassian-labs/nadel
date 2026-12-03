package graphql.nadel.query

import graphql.schema.GraphQLInterfaceType
import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLUnmodifiedType
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NadelOperationFactoryCacheTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        "type Query { node: Node } interface Node { id: ID } type A implements Node { id: ID } type B implements Node { id: ID }",
    )
    private val node = schema.getType("Node") as GraphQLInterfaceType
    private val a = schema.getObjectType("A")
    private val b = schema.getObjectType("B")
    private val createdCaches = mutableListOf<String>()
    private val configuredCaches = mutableMapOf<String, Map<*, *>>()
    private val factory = object : NadelOperationFactoryCache.Factory {
        override fun <K : Any, V : Any> createObjectTypeConditionsCache(): MutableMap<K, V> {
            createdCaches.add("objectTypeConditions")
            return ConcurrentHashMap<K, V>().also {
                configuredCaches["objectTypeConditions"] = it
            }
        }

        override fun <K : Any, V : Any> createPossibleObjectTypesCache(): MutableMap<K, V> {
            createdCaches.add("possibleObjectTypes")
            return ConcurrentHashMap<K, V>().also {
                configuredCaches["possibleObjectTypes"] = it
            }
        }

        override fun <K : Any, V : Any> createNarrowingResultCache(): MutableMap<K, V> {
            createdCaches.add("narrowingResult")
            return ConcurrentHashMap<K, V>().also {
                configuredCaches["narrowingResult"] = it
            }
        }
    }
    private val cache = NadelOperationFactoryCache(factory)

    @TestFactory
    fun `object type conditions are cached by condition list`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val key: List<GraphQLUnmodifiedType>,
            val expected: List<GraphQLObjectType>,
        )

        fun execute(testCase: TestCase) {
            // Given
            var misses = 0

            // When
            val first = cache.getObjectTypeConditions(testCase.key) { key ->
                assertEquals(testCase.key, key)
                misses++
                testCase.expected
            }
            val second = cache.getObjectTypeConditions(testCase.key.toList()) { error("Unexpected cache miss") }

            // Then
            assertEquals(testCase.expected, first)
            assertSame(first, second)
            assertEquals(1, misses)
            assertEquals(testCase.expected, configuredCaches.getValue("objectTypeConditions")[testCase.key])
        }

        return listOf(
            TestCase(name = "Node narrowed to A", key = listOf(node, a), expected = listOf(a)),
            TestCase(name = "Node narrowed to B", key = listOf(node, b), expected = listOf(b)),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `possible object types are cached independently for each type`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val key: GraphQLUnmodifiedType,
            val expected: Set<GraphQLObjectType>,
        )

        fun execute(testCase: TestCase) {
            // Given
            var misses = 0

            // When
            val first = cache.getPossibleObjectTypes(testCase.key) { key ->
                assertSame(testCase.key, key)
                misses++
                testCase.expected
            }
            val second = cache.getPossibleObjectTypes(testCase.key) { error("Unexpected cache miss") }

            // Then
            assertEquals(testCase.expected, first)
            assertSame(first, second)
            assertEquals(1, misses)
            assertEquals(testCase.expected, configuredCaches.getValue("possibleObjectTypes")[testCase.key])
        }

        return listOf(
            TestCase(name = "interface", key = node, expected = linkedSetOf(a, b)),
            TestCase(name = "concrete A", key = a, expected = setOf(a)),
            TestCase(name = "concrete B", key = b, expected = setOf(b)),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `narrowing results cache true and false answers`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val key: Set<List<GraphQLUnmodifiedType>>,
            val expected: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            var misses = 0

            // When
            val first = cache.getNarrowingResult(testCase.key) { key ->
                assertEquals(testCase.key, key)
                misses++
                testCase.expected
            }
            val second = cache.getNarrowingResult(testCase.key.reversed().toSet()) { error("Unexpected cache miss") }

            // Then
            assertEquals(testCase.expected, first)
            assertEquals(testCase.expected, second)
            assertEquals(1, misses)
            assertEquals(testCase.expected, configuredCaches.getValue("narrowingResult")[testCase.key])
        }

        return listOf(
            TestCase(name = "unrestricted interface", key = setOf(listOf(node)), expected = false),
            TestCase(name = "one concrete branch", key = setOf(listOf(node, a)), expected = true),
            TestCase(name = "all concrete branches", key = linkedSetOf(listOf(node, a), listOf(node, b)), expected = false),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `named maps are created once per cache instance rather than per lookup`() {
        // Given
        val initialCreations = createdCaches.groupingBy { it }.eachCount()
        val conditions = listOf<GraphQLUnmodifiedType>(node, a)

        // When
        cache.getObjectTypeConditions(conditions) { listOf(a) }
        cache.getPossibleObjectTypes(a) { setOf(a) }
        cache.getNarrowingResult(setOf(conditions)) { true }

        // Then
        assertEquals(mapOf("objectTypeConditions" to 1, "possibleObjectTypes" to 1, "narrowingResult" to 1), initialCreations)
        assertEquals(initialCreations, createdCaches.groupingBy { it }.eachCount())
    }

    @Test
    fun `cache instances do not share entries`() {
        // Given
        val other = NadelOperationFactoryCache(factory)
        val key = listOf<GraphQLUnmodifiedType>(node, a)
        var misses = 0

        // When
        val first = cache.getObjectTypeConditions(key) {
            misses++
            listOf(a)
        }
        val second = other.getObjectTypeConditions(key) {
            misses++
            listOf(a)
        }

        // Then
        assertEquals(listOf(a), first)
        assertEquals(listOf(a), second)
        assertEquals(2, misses)
    }
}
