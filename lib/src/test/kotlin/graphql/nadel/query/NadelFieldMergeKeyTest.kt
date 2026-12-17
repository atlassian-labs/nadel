package graphql.nadel.query

import graphql.Scalars.GraphQLBoolean
import graphql.language.Argument
import graphql.language.IntValue as LangIntValue
import graphql.language.NonNullType
import graphql.language.TypeName
import graphql.language.VariableDefinition
import graphql.nadel.query.argument.NadelArgument
import graphql.schema.GraphQLSchema
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.math.BigInteger
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame

class NadelFieldMergeKeyTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            type Query { node: Node }
            interface Node { id: ID! }
            type A implements Node { id: ID! config(limit: Int): Config otherConfig(limit: Int): Config }
            type B implements Node { id: ID! config(limit: Int): Config otherConfig(limit: Int): Config }
            interface Config { id: ID! name: String nested: Config }
            type ConfigA implements Config { id: ID! name: String nested: Config }
            type ConfigB implements Config { id: ID! name: String nested: Config }
        """.trimIndent(),
    )

    @Test
    fun `object type iteration order does not affect merge keys`() {
        // Given
        val field = field()
        val first = field.copy(objectTypeNames = linkedSetOf("A", "B"))
        val second = field.copy(objectTypeNames = linkedSetOf("B", "A"))

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
    }

    @Test
    fun `root object type names do not affect merge keys`() {
        // Given
        val first = field()
        val second = first.copy(objectTypeNames = linkedSetOf("B"))

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)
        val lookup = hashMapOf(firstKey to "matched")[secondKey]

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertEquals("matched", lookup)
        assertEquals(setOf("A"), first.objectTypeNames)
        assertEquals(setOf("B"), second.objectTypeNames)
    }

    @Test
    fun `child and descendant type ordering do not affect the merge key`() {
        // Given
        val first = field()
        fun reversed(field: NadelField): NadelField {
            return field.copy(
                objectTypeNames = field.objectTypeNames.reversed().toCollection(LinkedHashSet()),
                children = field.children.toList().reversed().associateTo(LinkedHashMap()) { (resultKey, fields) ->
                    resultKey to fields.reversed().mapTo(LinkedHashSet(), ::reversed)
                },
            )
        }
        val second = reversed(first)

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)
        val lookup = hashMapOf(firstKey to "matched")[secondKey]

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `schema and variable definitions do not affect merge keys`() {
        // Given
        val first = field()
        val secondSchema = schema.transform { it.additionalType(GraphQLBoolean) }
        fun copyForSchema(field: NadelField): NadelField {
            return field.copy(
                schema = secondSchema,
                variableDefinitions = mapOf(
                    "unused" to VariableDefinition("unused", TypeName("String")),
                ),
                children = field.children.mapValues { (_, fields) -> fields.mapTo(linkedSetOf(), ::copyForSchema) },
            )
        }
        val second = copyForSchema(first)

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
    }

    @Test
    fun `variable definitions are neither hashed nor compared at any depth`() {
        // Given
        val definitions = object : HashMap<String, VariableDefinition>() {
            var hashCalls = 0
            var equalityCalls = 0

            override fun hashCode(): Int {
                hashCalls++
                return super.hashCode()
            }

            override fun equals(other: Any?): Boolean {
                equalityCalls++
                return super.equals(other)
            }
        }
        definitions["first"] = VariableDefinition("first", TypeName("String"))
        val original = field()
        val first = original.withVariableDefinitions(definitions)
        val second = original.withVariableDefinitions(
            mapOf("second" to VariableDefinition("second", TypeName("String"))),
        )
        definitions.hashCalls = 0
        definitions.equalityCalls = 0

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)
        val lookup = hashMapOf(firstKey to "matched")[secondKey]

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertEquals("matched", lookup)
        assertEquals(0, definitions.hashCalls)
        assertEquals(0, definitions.equalityCalls)
    }

    @Test
    fun `root schema reference does not affect the merge key`() {
        // Given
        val first = field()
        val second = first.copy(schema = schema.transform { it.additionalType(GraphQLBoolean) })

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertNotSame(first.schema, second.schema)
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertEquals("matched", hashMapOf(firstKey to "matched")[secondKey])
    }

    @Test
    fun `child equality and hashes ignore descendant schema references`() {
        // Given
        val first = field(children = listOf(child("nested", children = listOf(child("id", level = 4)))))
        val otherSchema = schema.transform { it.additionalType(GraphQLBoolean) }
        val child = first.children.values.flatten().single()
        val second = first.copy(children = mapOf(child.resultKey to setOf(child.copy(schema = otherSchema))))

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)
        val lookup = hashMapOf(firstKey to "matched")[secondKey]

        // Then
        assertEquals(first.children, second.children)
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `merge key hashing reuses cached child hashes without walking descendants`() {
        // Given
        val first = field(children = listOf(child("nested", children = listOf(child("id", level = 4)))))
        val child = first.children.values.flatten().single()
        val descendants = object : LinkedHashSet<NadelField>(child.children.values.single()) {
            var iteratorCalls = 0

            override fun iterator(): MutableIterator<NadelField> {
                iteratorCalls++
                return super.iterator()
            }
        }
        val copiedChild = child.copy(children = mapOf(child.children.keys.single() to descendants))
        val parent = first.copy(children = mapOf(copiedChild.resultKey to setOf(copiedChild)))
        descendants.iteratorCalls = 0

        // When
        val key = NadelFieldMergeKey(parent)
        val firstHash = key.hashCode()
        val secondHash = key.hashCode()

        // Then
        assertEquals(firstHash, secondHash)
        assertEquals(0, descendants.iteratorCalls)
    }

    @Test
    fun `unrestricted child object type names do not affect merge keys`() {
        // Given
        val first = field(children = listOf(child("id")))
        val child = first.children.getValue("id").single()
        val second = first.copy(
            children = mapOf("id" to setOf(child.copy(objectTypeNames = setOf("ConfigA")))),
        )

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertEquals(firstKey, secondKey)
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
    }

    @Test
    fun `narrowed child object type names affect merge keys`() {
        // Given
        val first = field(
            children = listOf(child("id", objectTypeNames = setOf("ConfigA"), narrowedObjectTypeNames = true)),
        )
        val second = field(
            children = listOf(child("id", objectTypeNames = setOf("ConfigB"), narrowedObjectTypeNames = true)),
        )

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertNotEquals(firstKey, secondKey)
    }

    @Test
    fun `narrowed descendant object type names affect merge keys`() {
        // Given
        val first = field(
            children = listOf(
                child(
                    "nested",
                    children = listOf(
                        child("id", objectTypeNames = setOf("ConfigA"), narrowedObjectTypeNames = true, level = 4),
                    ),
                ),
            ),
        )
        val second = field(
            children = listOf(
                child(
                    "nested",
                    children = listOf(
                        child("id", objectTypeNames = setOf("ConfigB"), narrowedObjectTypeNames = true, level = 4),
                    ),
                ),
            ),
        )

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertNotEquals(firstKey, secondKey)
    }

    @TestFactory
    fun `execution properties affect merge keys`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val change: (NadelField) -> NadelField,
        )

        fun execute(testCase: TestCase) {
            // Given
            val first = field()
            val second = testCase.change(first)

            // When
            val firstKey = NadelFieldMergeKey(first)
            val secondKey = NadelFieldMergeKey(second)

            // Then
            assertNotEquals(firstKey, secondKey)
        }

        return listOf(
            TestCase("fieldName") { it.copy(fieldName = "otherConfig") },
            TestCase("alias") { it.copy(alias = "otherConfig") },
            TestCase("arguments") {
                val argument = schema.getObjectType("A").getFieldDefinition("config").getArgument("limit")
                it.copy(
                    arguments = mapOf(
                        "limit" to NadelArgument.from(Argument("limit", LangIntValue(BigInteger.ONE)), argument, emptyMap()),
                    ),
                )
            },
            TestCase("children") { it.copy(children = mapOf("id" to it.children.getValue("id"))) },
            TestCase("include") {
                it.copy(
                    variableDefinitions = mapOf(
                        "include" to VariableDefinition("include", NonNullType(TypeName("Boolean"))),
                    ),
                    include = NadelIncludeDependsOn.VariableTrue("include", default = null),
                )
            },
            TestCase("deferredExecutions") {
                it.copy(
                    deferredExecutions = setOf(
                        NadelDeferExecution(
                            label = "config",
                            objectTypeConditions = linkedSetOf(schema.getObjectType("A")),
                            includeDependsOn = NadelIncludeDependsOn.True,
                        ),
                    ),
                )
            },
            TestCase("level") { it.copy(level = it.level + 1) },
            TestCase("narrowedObjectTypeNames") { it.copy(narrowedObjectTypeNames = !it.narrowedObjectTypeNames) },
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `hash collisions still compare field signatures`() {
        // Given
        val field = field()
        val first = field.copy(alias = "Aa")
        val second = field.copy(alias = "BB")

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)

        // Then
        assertEquals("Aa".hashCode(), "BB".hashCode())
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertNotEquals(firstKey, secondKey)
    }

    @Test
    fun `hash collisions still compare child signatures`() {
        // Given
        val field = field(children = listOf(child("id")))
        val child = field.children.getValue("id").single()
        val firstChild = child.copy(alias = "Aa")
        val secondChild = child.copy(alias = "BB")
        val first = field.copy(children = mapOf(firstChild.resultKey to setOf(firstChild)))
        val second = field.copy(children = mapOf(secondChild.resultKey to setOf(secondChild)))

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(second)
        val lookup = hashMapOf(firstKey to "first", secondKey to "second")

        // Then
        assertEquals(firstKey.hashCode(), secondKey.hashCode())
        assertNotEquals(firstKey, secondKey)
        assertEquals(2, lookup.size)
        assertEquals("first", lookup[firstKey])
        assertEquals("second", lookup[secondKey])
    }

    @Test
    fun `hashCode does not walk descendants after construction`() {
        // Given
        val original = field()
        var childReads = 0
        val children = object : Map<String, Set<NadelField>> by original.children {
            override val entries: Set<Map.Entry<String, Set<NadelField>>>
                get() {
                    childReads++
                    return original.children.entries
                }
        }
        val first = original.copy(children = children)
        val constructionReads = childReads

        // When
        val firstKey = NadelFieldMergeKey(first)
        val secondKey = NadelFieldMergeKey(first)
        val hashes = List(3) { firstKey.hashCode() }

        // Then
        assertEquals(true, constructionReads > 0)
        assertEquals(firstKey, secondKey)
        assertEquals(List(3) { secondKey.hashCode() }, hashes)
        assertEquals(constructionReads, childReads)
    }

    private fun field(
        children: List<NadelField> = listOf(
            child("id"),
            child("name"),
            child("nested", children = listOf(child("id", level = 4), child("name", level = 4))),
        ),
    ): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("A"),
            narrowedObjectTypeNames = true,
            fieldName = "config",
            alias = null,
            arguments = emptyMap(),
            children = children.groupBy { it.resultKey }.mapValues { (_, fields) -> fields.toSet() },
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 2,
            deferredExecutionConditions = emptyMap(),
        )
    }

    private fun NadelField.withVariableDefinitions(definitions: Map<String, VariableDefinition>): NadelField {
        return copy(
            variableDefinitions = definitions,
            children = children.mapValues { (_, fields) ->
                fields.mapTo(LinkedHashSet()) { it.withVariableDefinitions(definitions) }
            },
        )
    }

    private fun child(
        fieldName: String,
        objectTypeNames: Set<String> = linkedSetOf("ConfigA", "ConfigB"),
        narrowedObjectTypeNames: Boolean = false,
        children: List<NadelField> = emptyList(),
        level: Int = 3,
    ): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = objectTypeNames,
            narrowedObjectTypeNames = narrowedObjectTypeNames,
            fieldName = fieldName,
            alias = null,
            arguments = emptyMap(),
            children = children.groupBy { it.resultKey }.mapValues { (_, fields) -> fields.toSet() },
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = level,
            deferredExecutionConditions = emptyMap(),
        )
    }
}
