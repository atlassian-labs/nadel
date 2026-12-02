package graphql.nadel.query.argument

import graphql.Scalars.GraphQLInt
import graphql.language.IntValue as LangIntValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentIntValueTest {
    @Test
    fun `converts the integer to literals and executable values`() {
        // Given
        val input = 123.toBigInteger()
        val value = NadelArgumentIntValue(input)

        // When
        val literal = value.toValue(emptyMap())
        val executable = value.makeExecutable(emptyMap(), GraphQLInt)

        // Then
        assertEquals(input, assertIs<LangIntValue>(literal).value)
        assertNotNull(executable)
        assertEquals("Int", executable.typeName)
        assertEquals(input, assertIs<LangIntValue>(executable.value).value)
    }
}
