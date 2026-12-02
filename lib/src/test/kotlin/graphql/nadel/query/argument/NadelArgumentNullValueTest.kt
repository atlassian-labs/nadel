package graphql.nadel.query.argument

import graphql.Scalars.GraphQLString
import graphql.language.NullValue as LangNullValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NadelArgumentNullValueTest {
    @Test
    fun `converts to an AST null`() {
        // Given
        val value = NadelArgumentNullValue

        // When
        val literal = value.toValue(emptyMap())

        // Then
        assertIs<LangNullValue>(literal)
    }

    @Test
    fun `materializes as Kotlin null`() {
        // Given
        val value = NadelArgumentNullValue

        // When
        val executable = value.makeExecutable(emptyMap(), GraphQLString)

        // Then
        assertNotNull(executable)
        assertEquals("String", executable.typeName)
        assertNull(executable.value)
    }

    @Test
    fun `materializes without request variables`() {
        // Given
        val value = NadelArgumentNullValue

        // When
        val executable = value.makeExecutable(GraphQLString)

        // Then
        assertEquals("String", executable.typeName)
        assertNull(executable.value)
    }
}
