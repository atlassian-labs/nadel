package graphql.nadel.query.argument

import graphql.Scalars.GraphQLBoolean
import graphql.language.BooleanValue as LangBooleanValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

class NadelArgumentBooleanValueTest {
    @Test
    fun `converts booleans to literals and executable values`() {
        for (input in listOf(false, true)) {
            // Given
            val value = NadelArgumentBooleanValue(input)

            // When
            val literal = value.toValue(emptyMap())
            val executable = value.makeExecutable(emptyMap(), GraphQLBoolean)

            // Then
            assertEquals(input, assertIs<LangBooleanValue>(literal).isValue)
            assertNotNull(executable)
            assertEquals("Boolean", executable.typeName)
            assertEquals(input, assertIs<LangBooleanValue>(executable.value).isValue)
        }
    }
}
