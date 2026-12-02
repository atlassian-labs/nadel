package graphql.nadel.query.argument

import graphql.Scalars.GraphQLString
import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.Argument
import graphql.language.NullValue as LangNullValue
import graphql.language.StringValue as LangStringValue
import graphql.scalars.ExtendedScalars.Json
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLNonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class NadelArgumentTest {
    @Test
    fun `retains original definitions without comparing their identity`() {
        // Given
        val argument = Argument("input", LangStringValue("hello"))
        val argumentDef = GraphQLArgument.newArgument()
            .name("input")
            .type(GraphQLString)
            .build()
        val otherArgumentDef = argumentDef.transform {
            it.description("Another definition")
        }

        // When
        val normalized = NadelArgument.from(argument, argumentDef, emptyMap())
        val otherNormalized = NadelArgument.from(argument, otherArgumentDef, emptyMap())

        // Then
        assertSame(argumentDef, normalized.argumentDef.value)
        assertSame(otherArgumentDef, otherNormalized.argumentDef.value)
        assertSame(argumentDef.type, normalized.argumentDef.type)
        assertEquals(NadelArgumentStringValue("hello"), normalized.value)
        assertEquals(normalized, otherNormalized)
        assertEquals(normalized.hashCode(), otherNormalized.hashCode())
    }

    @Test
    fun `argument names and normalized values remain part of equality`() {
        // Given
        val definition = definition(GraphQLString)
        val argument = NadelArgument("input", definition, NadelArgumentStringValue("hello"))

        // When
        val differentName = argument.copy(name = "other")
        val differentValue = argument.copy(value = NadelArgumentStringValue("other"))

        // Then
        assertNotEquals(argument, differentName)
        assertNotEquals(argument, differentValue)
    }

    @Test
    fun `rejects custom scalar null literals for non-null arguments`() {
        // Given
        val argumentDef = GraphQLArgument.newArgument()
            .name("input")
            .type(GraphQLNonNull.nonNull(Json))
            .build()
        val argument = NadelArgument.from(
            Argument("input", LangNullValue.of()),
            argumentDef,
            emptyMap(),
        )
        val expectedError = NonNullableValueCoercedAsNullException(argumentDef)

        // When
        val error = assertFailsWith<NonNullableValueCoercedAsNullException> {
            argument.makeExecutable(emptyMap())
        }

        // Then
        assertEquals(expectedError.toSpecification(), error.toSpecification())
    }

    @Test
    fun `allows null for nullable arguments`() {
        // Given
        val argument = NadelArgument(
            name = "input",
            argumentDef = NadelArgumentDefinition(
                GraphQLArgument.newArgument()
                    .name("input")
                    .type(GraphQLString)
                    .build(),
            ),
            value = NadelArgumentNullValue,
        )

        // When
        val executable = argument.makeExecutable(emptyMap())

        // Then
        assertNotNull(executable)
        assertEquals("String", executable.typeName)
        assertNull(executable.value)
    }

    @Test
    fun `allows non-null values for non-null arguments`() {
        // Given
        val argument = NadelArgument(
            name = "input",
            argumentDef = NadelArgumentDefinition(
                GraphQLArgument.newArgument()
                    .name("input")
                    .type(GraphQLNonNull.nonNull(GraphQLString))
                    .build(),
            ),
            value = NadelArgumentStringValue("hello"),
        )

        // When
        val executable = argument.makeExecutable(emptyMap())

        // Then
        assertNotNull(executable)
        assertEquals("String!", executable.typeName)
        assertEquals("hello", assertIs<LangStringValue>(executable.value).value)
    }

    @Test
    fun `preserves argument-specific errors for null non-null arguments`() {
        // Given
        val argumentDef = GraphQLArgument.newArgument()
            .name("input")
            .type(GraphQLNonNull.nonNull(GraphQLString))
            .build()
        val argument = NadelArgument(
            name = argumentDef.name,
            argumentDef = NadelArgumentDefinition(argumentDef),
            value = NadelArgumentNullValue,
        )
        val expectedError = NonNullableValueCoercedAsNullException(argumentDef)

        // When
        val error = assertFailsWith<NonNullableValueCoercedAsNullException> {
            argument.makeExecutable(emptyMap())
        }

        // Then
        assertEquals(expectedError.message, error.message)
        assertEquals(expectedError.toSpecification(), error.toSpecification())
    }

    private fun definition(type: GraphQLInputType): NadelArgumentDefinition {
        return NadelArgumentDefinition(GraphQLArgument.newArgument().name("input").type(type).build())
    }
}
