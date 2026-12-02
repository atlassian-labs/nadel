package graphql.nadel.query.argument

import graphql.language.EnumValue as LangEnumValue
import graphql.schema.GraphQLEnumType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentEnumValueTest {
    @Test
    fun `converts the enum name rather than its schema backing value`() {
        // Given
        val type = GraphQLEnumType.newEnum().name("Status").value("ACTIVE", 17).build()
        val value = NadelArgumentEnumValue("ACTIVE")

        // When
        val literal = value.toValue(emptyMap())
        val executable = value.makeExecutable(emptyMap(), type)

        // Then
        assertEquals("ACTIVE", assertIs<LangEnumValue>(literal).name)
        assertNotNull(executable)
        assertEquals("Status", executable.typeName)
        assertEquals("ACTIVE", assertIs<LangEnumValue>(executable.value).name)
    }
}
