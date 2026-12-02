package graphql.nadel.query

import graphql.language.TypeName
import graphql.language.VariableDefinition
import graphql.schema.GraphQLSchema
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame

class NadelFieldTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            type Query { node: Node }
            interface Node { id: ID! }
            type A implements Node { id: ID! config: Config }
            type B implements Node { id: ID! config: Config }
            type Config { id: ID! name: String }
        """.trimIndent(),
    )

    @Test
    fun `type and child ordering do not affect equality or hashing`() {
        // Given
        val config = config()
        val first = config.copy(objectTypeNames = linkedSetOf("A", "B"))
        val second = first.copy(
            objectTypeNames = linkedSetOf("B", "A"),
            children = first.children.toList().reversed().toMap(LinkedHashMap()),
        )

        // When
        val lookup = hashMapOf(first to "matched")[second]

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals("matched", lookup)
        assertEquals(listOf("A", "B"), first.objectTypeNames.toList())
        assertEquals(listOf("B", "A"), second.objectTypeNames.toList())
        assertEquals(listOf("id", "name"), first.children.values.flatten().map { it.resultKey })
        assertEquals(listOf("name", "id"), second.children.values.flatten().map { it.resultKey })
    }

    @Test
    fun `schema and variable definitions do not affect equality or hashing at any depth`() {
        // Given
        val first = node(config())
        val otherSchema = schema.transform { }
        val otherDefinitions = object : HashMap<String, VariableDefinition>() {
            override fun hashCode(): Int = error("Variable definitions must not be hashed")

            override fun equals(other: Any?): Boolean = error("Variable definitions must not be compared")
        }
        otherDefinitions["unused"] = VariableDefinition("unused", TypeName("String"))
        fun copyWithModifiedSchemaAndVariableDefinitions(field: NadelField): NadelField {
            return field.copy(
                schema = otherSchema,
                variableDefinitions = otherDefinitions,
                children = field.children.mapValues { (_, fields) ->
                    fields.mapTo(LinkedHashSet(), ::copyWithModifiedSchemaAndVariableDefinitions)
                },
            )
        }
        val second = copyWithModifiedSchemaAndVariableDefinitions(first)

        // When
        val lookup = hashMapOf(first to "matched")[second]

        // Then
        assertNotSame(first.schema, second.schema)
        assertEquals(first, second)
        assertEquals(second, first)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `different cached hashes skip property comparison`() {
        // Given
        val config = config()
        val typeNames = object : LinkedHashSet<String>(config.objectTypeNames) {
            var equalityCalls = 0

            override fun equals(other: Any?): Boolean {
                equalityCalls++
                return super.equals(other)
            }
        }
        val first = config.copy(objectTypeNames = typeNames)
        val second = config.copy(level = config.level + 1)

        // When
        val equal = first == second

        // Then
        assertNotEquals(first.hashCode(), second.hashCode())
        assertEquals(false, equal)
        assertEquals(0, typeNames.equalityCalls)
    }

    @Test
    fun `hash collisions do not make different children equal`() {
        // Given
        val config = config(children = listOf(leaf("id")))
        val child = config.children.values.flatten().single()
        val firstChild = child.copy(alias = "Aa")
        val secondChild = child.copy(alias = "BB")
        val first = config.copy(children = mapOf(firstChild.resultKey to setOf(firstChild)))
        val second = config.copy(children = mapOf(secondChild.resultKey to setOf(secondChild)))

        // When
        val lookup = hashMapOf(first to "first", second to "second")

        // Then
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, second)
        assertEquals(2, lookup.size)
        assertEquals("first", lookup[first])
        assertEquals("second", lookup[second])
    }

    @Test
    fun `field hashes are computed once and reused by parents`() {
        // Given
        val config = config()
        val children = object : AbstractMap<String, Set<NadelField>>() {
            var entrySetReads = 0

            override val entries: Set<Map.Entry<String, Set<NadelField>>>
                get() {
                    entrySetReads++
                    return config.children.entries
                }
        }
        val field = config.copy(children = children)

        // When
        val firstHash = field.hashCode()
        val secondHash = field.hashCode()
        val parent = node(field)
        val lookup = hashMapOf(parent to "matched")[parent]

        // Then
        assertEquals(firstHash, secondHash)
        assertEquals(1, children.entrySetReads)
        assertEquals("matched", lookup)
    }

    @Test
    fun `copies recompute the hash from updated properties`() {
        // Given
        val original = config()
        val expected = config(alias = "renamed")

        // When
        val copy = original.copy(alias = "renamed")
        val lookup = hashMapOf(copy to "matched")[expected]

        // Then
        assertNotEquals(original, copy)
        assertEquals(expected, copy)
        assertEquals(expected.hashCode(), copy.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `deferred type accumulation does not affect the cached hash`() {
        // Given
        val execution = NadelDeferExecution(
            label = "details",
            objectTypeConditions = mutableSetOf(schema.getObjectType("A")),
            includeDependsOn = NadelIncludeDependsOn.True,
        )
        val field = config().copy(deferredExecutions = setOf(execution))
        val parent = node(field)
        val originalHash = field.hashCode()
        val parentHash = parent.hashCode()

        // When
        execution.objectTypeConditions.add(schema.getObjectType("B"))
        val copy = field.copy()

        // Then
        assertEquals(field, copy)
        assertEquals(originalHash, field.hashCode())
        assertEquals(originalHash, copy.hashCode())
        assertEquals(parentHash, parent.hashCode())
        assertEquals(listOf("A", "B"), execution.objectTypeConditions.map { it.name })
    }

    @Test
    fun `object type conditions affect field equality`() {
        // Given
        val first = config()
        val second = first.copy(objectTypeNames = setOf("B"))

        // When
        val equals = first == second

        // Then
        assertEquals(false, equals)
    }

    @Test
    fun `result key uses the alias when present`() {
        // Given
        val field = config()
        val aliasedField = config(alias = "settings")

        // When
        val keys = field.resultKey to aliasedField.resultKey

        // Then
        assertEquals("config" to "settings", keys)
    }

    private fun config(
        alias: String? = null,
        children: List<NadelField> = listOf(leaf("id"), leaf("name")),
    ): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("A"),
            narrowedObjectTypeNames = true,
            fieldName = "config",
            alias = alias,
            arguments = emptyMap(),
            children = children.associate { it.resultKey to setOf(it) },
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 2,
        )
    }

    private fun leaf(fieldName: String): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("Config"),
            narrowedObjectTypeNames = false,
            fieldName = fieldName,
            alias = null,
            arguments = emptyMap(),
            children = emptyMap(),
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 3,
        )
    }

    private fun node(config: NadelField): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("Query"),
            narrowedObjectTypeNames = false,
            fieldName = "node",
            alias = null,
            arguments = emptyMap(),
            children = mapOf(config.resultKey to setOf(config)),
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 1,
        )
    }
}
