package graphql.nadel.query.argument

import graphql.Scalars.GraphQLInt
import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.IntValue as LangIntValue
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentArrayValueTest {
    @Test
    fun `coerces scalar array elements into nested lists during materialization`() {
        // Given
        val value = NadelArgumentArrayValue(listOf(
            NadelArgumentIntValue(1.toBigInteger()),
            NadelArgumentArrayValue(listOf(NadelArgumentIntValue(2.toBigInteger()))),
            NadelArgumentNullValue,
        ))
        val type = GraphQLList.list(GraphQLList.list(GraphQLInt))

        // When
        val executable = value.makeExecutable(emptyMap(), type)

        // Then
        assertNotNull(executable)
        assertEquals("[[Int]]", executable.typeName)
        val values = assertIs<List<*>>(executable.value).map { row ->
            row?.let {
                assertIs<List<*>>(it).map { element ->
                    assertIs<LangIntValue>(element).value
                }
            }
        }
        assertEquals(listOf(listOf(1.toBigInteger()), listOf(2.toBigInteger()), null), values)
    }

    @Test
    fun `rejects null elements of non-null lists during materialization`() {
        // Given
        val value = NadelArgumentArrayValue(listOf(NadelArgumentNullValue))
        val elementType = GraphQLNonNull.nonNull(GraphQLInt)
        val type = GraphQLList.list(elementType)
        val expectedError = NonNullableValueCoercedAsNullException(elementType)

        // When
        val error = assertFailsWith<NonNullableValueCoercedAsNullException> {
            value.makeExecutable(emptyMap(), type)
        }

        // Then
        assertEquals(expectedError.toSpecification(), error.toSpecification())
    }
}
