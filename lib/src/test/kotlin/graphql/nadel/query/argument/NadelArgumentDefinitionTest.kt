package graphql.nadel.query.argument

import graphql.Scalars.GraphQLInt
import graphql.Scalars.GraphQLString
import graphql.language.StringValue as LangStringValue
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLEnumType
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class NadelArgumentDefinitionTest {
    @Test
    fun `equivalent independently constructed types have equal definitions and hashes`() {
        // Given
        val factories = listOf<() -> GraphQLInputType>(
            { GraphQLString.transform { it.description("Copy") } },
            { GraphQLNonNull.nonNull(GraphQLString) },
            { GraphQLList.list(GraphQLString) },
            { GraphQLList.list(GraphQLList.list(GraphQLString)) },
            { GraphQLNonNull.nonNull(GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString))) },
            { GraphQLEnumType.newEnum().name("Status").value("ACTIVE").build() },
            { GraphQLInputObjectType.newInputObject().name("Input").field { it.name("value").type(GraphQLString) }.build() },
        )

        for (factory in factories) {
            val first = definition(factory())
            val second = definition(factory())
            val third = definition(factory())

            // When
            val lookup = hashMapOf(first to "matched")[second]

            // Then
            assertEquals(first, first)
            assertEquals(first, second)
            assertEquals(second, first)
            assertEquals(second, third)
            assertEquals(first, third)
            assertEquals(first.hashCode(), second.hashCode())
            assertEquals("matched", lookup)
        }
    }

    @Test
    fun `different named types and wrapper shapes stay distinct`() {
        // Given
        val definitions = listOf<GraphQLInputType>(
            GraphQLString,
            GraphQLInt,
            GraphQLNonNull.nonNull(GraphQLString),
            GraphQLList.list(GraphQLString),
            GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString)),
            GraphQLNonNull.nonNull(GraphQLList.list(GraphQLString)),
            GraphQLNonNull.nonNull(GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString))),
            GraphQLList.list(GraphQLList.list(GraphQLString)),
        ).map { definition(it) }

        // When
        val distinct = definitions.toSet()

        // Then
        assertEquals(definitions.size, distinct.size)
        for ((firstIndex, first) in definitions.withIndex()) {
            for ((secondIndex, second) in definitions.withIndex()) {
                assertEquals(firstIndex == secondIndex, first == second)
            }
        }
        assertEquals(false, definitions.first().equals(null))
        assertEquals(false, definitions.first().equals("input"))
    }

    @Test
    fun `definition exposes original name type and default value`() {
        // Given
        val original = GraphQLArgument.newArgument()
            .name("input")
            .type(GraphQLString)
            .defaultValueLiteral(LangStringValue("hello"))
            .build()

        // When
        val definition = NadelArgumentDefinition(original)

        // Then
        assertSame(original, definition.value)
        assertEquals(original.name, definition.name)
        assertSame(original.type, definition.type)
        assertSame(original.argumentDefaultValue, definition.defaultValue)
    }

    @Test
    fun `definition hash uses deterministic wrapper syntax`() {
        // Given
        val definition = definition(GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString)))
        val elementHash = 31 * "String".hashCode() + '!'.code
        val listHash = 31 * elementHash + '['.code

        // When
        val hash = definition.hashCode()

        // Then
        assertEquals(31 * "input".hashCode() + listHash, hash)
    }

    @Test
    fun `different argument names remain distinct`() {
        // Given
        val definition = definition(GraphQLString)

        // When
        val differentName = NadelArgumentDefinition(definition.value.transform { it.name("other") })

        // Then
        assertNotEquals(definition, differentName)
    }

    private fun definition(type: GraphQLInputType): NadelArgumentDefinition {
        return NadelArgumentDefinition(GraphQLArgument.newArgument().name("input").type(type).build())
    }
}
