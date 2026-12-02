package graphql.nadel.query.argument

import graphql.Scalars.GraphQLFloat
import graphql.language.FloatValue as LangFloatValue
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentFloatValueTest {
    @Test
    fun `converts the decimal to literals and executable values`() {
        // Given
        val input = BigDecimal("1.25")
        val value = NadelArgumentFloatValue(input)

        // When
        val literal = value.toValue(emptyMap())
        val executable = value.makeExecutable(emptyMap(), GraphQLFloat)

        // Then
        assertEquals(input, assertIs<LangFloatValue>(literal).value)
        assertNotNull(executable)
        assertEquals("Float", executable.typeName)
        assertEquals(input, assertIs<LangFloatValue>(executable.value).value)
    }
}
