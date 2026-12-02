package graphql.nadel.query.argument

import graphql.Scalars.GraphQLInt
import graphql.execution.InputMapDefinesTooManyFieldsException
import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.IntValue as LangIntValue
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLInputObjectField
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLNonNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentObjectValueTest {
    @Test
    fun `omits input field schema defaults`() {
        // Given
        val type = GraphQLInputObjectType.newInputObject()
            .name("Input")
            .field {
                it.name("limit").type(GraphQLInt).defaultValueLiteral(LangIntValue(20.toBigInteger()))
            }
            .build()
        val value = NadelArgumentObjectValue(emptyMap())

        // When
        val executable = value.makeExecutable(emptyMap(), type)

        // Then
        assertNotNull(executable)
        assertEquals(emptyMap<String, NormalizedInputValue>(), assertIs<Map<*, *>>(executable.value))
    }

    @Test
    fun `rejects fields missing from the input type`() {
        // Given
        val type = GraphQLInputObjectType.newInputObject()
            .name("Input")
            .field { it.name("limit").type(GraphQLInt) }
            .build()
        val value = NadelArgumentObjectValue(mapOf("unknown" to NadelArgumentIntValue(1.toBigInteger())))
        val expectedError = InputMapDefinesTooManyFieldsException(type, "unknown")

        // When
        val error = assertFailsWith<InputMapDefinesTooManyFieldsException> {
            value.makeExecutable(emptyMap(), type)
        }

        // Then
        assertEquals(expectedError.toSpecification(), error.toSpecification())
    }

    @Test
    fun `rejects omitted required input fields`() {
        // Given
        val field = GraphQLInputObjectField.newInputObjectField()
            .name("limit")
            .type(GraphQLNonNull.nonNull(GraphQLInt))
            .build()
        val type = GraphQLInputObjectType.newInputObject().name("Input").field(field).build()
        val value = NadelArgumentObjectValue(emptyMap())
        val expectedError = NonNullableValueCoercedAsNullException(field)

        // When
        val error = assertFailsWith<NonNullableValueCoercedAsNullException> {
            value.makeExecutable(emptyMap(), type)
        }

        // Then
        assertEquals(expectedError.toSpecification(), error.toSpecification())
    }
}
