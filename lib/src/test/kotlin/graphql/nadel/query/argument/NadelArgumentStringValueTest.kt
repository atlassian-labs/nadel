package graphql.nadel.query.argument

import graphql.Scalars.GraphQLString
import graphql.language.EnumValue as LangEnumValue
import graphql.language.StringValue as LangStringValue
import graphql.schema.GraphQLEnumType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentStringValueTest {
    @Test
    fun `converts the string to literals and executable values`() {
        // Given
        val value = NadelArgumentStringValue("hello")

        // When
        val literal = value.toValue(emptyMap())
        val executable = value.makeExecutable(emptyMap(), GraphQLString)

        // Then
        assertEquals("hello", assertIs<LangStringValue>(literal).value)
        assertNotNull(executable)
        assertEquals("String", executable.typeName)
        assertEquals("hello", assertIs<LangStringValue>(executable.value).value)
    }

    @Test
    fun `materializes a matching enum name as an enum literal`() {
        // Given
        val type = GraphQLEnumType.newEnum().name("Status").value("ACTIVE", 17).build()
        val value = NadelArgumentStringValue("ACTIVE")

        // When
        val executable = value.makeExecutable(emptyMap(), type)

        // Then
        assertNotNull(executable)
        assertEquals("Status", executable.typeName)
        assertEquals("ACTIVE", assertIs<LangEnumValue>(executable.value).name)
    }

    @Test
    fun `rejects an unknown enum name`() {
        // Given
        val type = GraphQLEnumType.newEnum().name("Status").value("ACTIVE", 17).build()
        val value = NadelArgumentStringValue("UNKNOWN")

        // When
        val error = assertFailsWith<IllegalArgumentException> {
            value.makeExecutable(emptyMap(), type)
        }

        // Then
        assertEquals("Invalid enum value", error.message)
    }
}
