package graphql.nadel.query

import graphql.introspection.Introspection.SchemaMetaFieldDef
import graphql.introspection.Introspection.TypeMetaFieldDef
import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.Argument
import graphql.language.Field
import graphql.language.IntValue
import graphql.nadel.engine.util.getField
import graphql.schema.GraphQLFieldDefinition
import graphql.schema.GraphQLFieldsContainer
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.math.BigInteger
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class NadelFieldSignatureKeyTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            type Query { config(limit: Int, offset: Int): Config }
            type Config { id: ID! }
        """.trimIndent(),
    )

    @Test
    fun `alias matching the field name is equivalent to no alias`() {
        // Given
        val field = Field.newField("config").build()
        val aliasedField = Field.newField("config").alias("config").build()

        // When
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), isDeferred = false)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, aliasedField, emptyMap(), isDeferred = false)

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(null, second.alias)
    }

    @Test
    fun `different aliases produce different signatures`() {
        // Given
        val firstField = Field.newField("config").alias("first").build()
        val secondField = Field.newField("config").alias("second").build()

        // When
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, firstField, emptyMap(), isDeferred = false)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, secondField, emptyMap(), isDeferred = false)

        // Then
        assertNotEquals(first, second)
        assertEquals("first", first.alias)
        assertEquals("second", second.alias)
    }

    @Test
    fun `argument order does not affect signatures or hashes`() {
        // Given
        val arguments = listOf(
            Argument("limit", IntValue(BigInteger.ONE)),
            Argument("offset", IntValue(BigInteger.TEN)),
        )
        val firstField = Field.newField("config").arguments(arguments).build()
        val secondField = Field.newField("config").arguments(arguments.reversed()).build()

        // When
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, firstField, emptyMap(), isDeferred = false)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, secondField, emptyMap(), isDeferred = false)

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(setOf("limit", "offset"), first.arguments.keys)
    }

    @Test
    fun `deferred and eager fields have different signatures`() {
        // Given
        val field = Field.newField("config").build()

        // When
        val eager = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), isDeferred = false)
        val deferred = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), isDeferred = true)

        // Then
        assertNotEquals(eager, deferred)
    }

    @Test
    fun `signature lookup supports introspection fields`() {
        // Given
        val field = Field.newField("__typename").build()
        val objectType = schema.getObjectType("Config")

        // When
        val signature = NadelFieldSignatureKey.from(schema, objectType, field, emptyMap(), isDeferred = false)

        // Then
        assertEquals(
            NadelFieldSignatureKey(
                objectTypeName = "Config",
                alias = null,
                fieldName = "__typename",
                arguments = emptyMap(),
                isDeferred = false,
            ),
            signature,
        )
    }

    @TestFactory
    fun `field lookup respects introspection field scope`(): List<DynamicTest> {
        data class TestCase(
            val parent: GraphQLFieldsContainer,
            val fieldName: String,
            val expected: GraphQLFieldDefinition?,
        )

        val query = schema.queryType
        val config = schema.getObjectType("Config")
        return listOf(
            TestCase(query, "config", query.getFieldDefinition("config")),
            TestCase(query, "__schema", SchemaMetaFieldDef),
            TestCase(query, "__type", TypeMetaFieldDef),
            TestCase(query, "__typename", TypeNameMetaFieldDef),
            TestCase(query, "missing", null),
            TestCase(config, "id", config.getFieldDefinition("id")),
            TestCase(config, "__typename", TypeNameMetaFieldDef),
            TestCase(config, "__schema", null),
            TestCase(config, "__type", null),
            TestCase(config, "missing", null),
        ).map { testCase ->
            DynamicTest.dynamicTest("${testCase.parent.name}.${testCase.fieldName}") {
                // Given
                val parent = testCase.parent

                // When
                val definition = schema.getField(parent, testCase.fieldName)

                // Then
                assertEquals(testCase.expected, definition)
            }
        }
    }
}
