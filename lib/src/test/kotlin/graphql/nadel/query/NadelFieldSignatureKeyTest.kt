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
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), deferExecution = null)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, aliasedField, emptyMap(), deferExecution = null)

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
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, firstField, emptyMap(), deferExecution = null)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, secondField, emptyMap(), deferExecution = null)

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
        val first = NadelFieldSignatureKey.from(schema, schema.queryType, firstField, emptyMap(), deferExecution = null)
        val second = NadelFieldSignatureKey.from(schema, schema.queryType, secondField, emptyMap(), deferExecution = null)

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals(setOf("limit", "offset"), first.arguments.keys)
    }

    @Test
    fun `deferred and eager fields have different signatures`() {
        // Given
        val field = Field.newField("config").build()
        val deferExecution = NadelDeferExecution(
            label = "deferred",
            objectTypeConditions = mutableSetOf(schema.queryType),
            includeDependsOn = NadelIncludeDependsOn.True,
        )

        // When
        val eager = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), deferExecution = null)
        val deferred = NadelFieldSignatureKey.from(schema, schema.queryType, field, emptyMap(), deferExecution = deferExecution)

        // Then
        assertNotEquals(eager, deferred)
    }

    @Test
    fun `signature lookup supports introspection fields`() {
        // Given
        val field = Field.newField("__typename").build()
        val objectType = schema.getObjectType("Config")

        // When
        val signature = NadelFieldSignatureKey.from(schema, objectType, field, emptyMap(), deferExecution = null)

        // Then
        assertEquals(
            NadelFieldSignatureKey(
                objectTypeName = "Config",
                alias = null,
                fieldName = "__typename",
                arguments = emptyMap(),
                deferExecution = null,
            ),
            signature,
        )
    }

    @TestFactory
    fun `field lookup respects introspection field scope`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val parent: GraphQLFieldsContainer,
            val fieldName: String,
            val expected: GraphQLFieldDefinition?,
        )

        val query = schema.queryType
        val config = schema.getObjectType("Config")

        fun execute(testCase: TestCase) {
            // Given
            val parent = testCase.parent

            // When
            val definition = schema.getField(parent, testCase.fieldName)

            // Then
            assertEquals(testCase.expected, definition)
        }

        return listOf(
            TestCase(
                name = "Query.config",
                parent = query,
                fieldName = "config",
                expected = query.getFieldDefinition("config"),
            ),
            TestCase(
                name = "Query.__schema",
                parent = query,
                fieldName = "__schema",
                expected = SchemaMetaFieldDef,
            ),
            TestCase(
                name = "Query.__type",
                parent = query,
                fieldName = "__type",
                expected = TypeMetaFieldDef,
            ),
            TestCase(
                name = "Query.__typename",
                parent = query,
                fieldName = "__typename",
                expected = TypeNameMetaFieldDef,
            ),
            TestCase(
                name = "Query.missing",
                parent = query,
                fieldName = "missing",
                expected = null,
            ),
            TestCase(
                name = "Config.id",
                parent = config,
                fieldName = "id",
                expected = config.getFieldDefinition("id"),
            ),
            TestCase(
                name = "Config.__typename",
                parent = config,
                fieldName = "__typename",
                expected = TypeNameMetaFieldDef,
            ),
            TestCase(
                name = "Config.__schema",
                parent = config,
                fieldName = "__schema",
                expected = null,
            ),
            TestCase(
                name = "Config.__type",
                parent = config,
                fieldName = "__type",
                expected = null,
            ),
            TestCase(
                name = "Config.missing",
                parent = config,
                fieldName = "missing",
                expected = null,
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }
}
