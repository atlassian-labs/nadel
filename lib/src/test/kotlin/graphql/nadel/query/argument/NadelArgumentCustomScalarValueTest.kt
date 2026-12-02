package graphql.nadel.query.argument

import graphql.language.NullValue as LangNullValue
import graphql.language.ObjectValue as LangObjectValue
import graphql.scalars.ExtendedScalars.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NadelArgumentCustomScalarValueTest {
    @Test
    fun `keeps null as an AST node when converting to a literal`() {
        // Given
        val value = NadelArgumentCustomScalarValue(NadelArgumentNullValue)

        // When
        val literal = value.toValue(emptyMap())

        // Then
        assertIs<LangNullValue>(literal)
    }

    @Test
    fun `materializes root null as Kotlin null`() {
        // Given
        val value = NadelArgumentCustomScalarValue(NadelArgumentNullValue)

        // When
        val executable = value.makeExecutable(emptyMap(), Json)

        // Then
        assertNotNull(executable)
        assertEquals("JSON", executable.typeName)
        assertNull(executable.value)
    }

    @Test
    fun `preserves nested nulls in opaque scalar objects`() {
        // Given
        val value = NadelArgumentCustomScalarValue(NadelArgumentObjectValue(mapOf(
            "missing" to NadelArgumentNullValue,
        )))

        // When
        val executable = value.makeExecutable(emptyMap(), Json)

        // Then
        assertNotNull(executable)
        val literal = assertIs<LangObjectValue>(executable.value)
        assertEquals(listOf("missing"), literal.objectFields.map { it.name })
        assertIs<LangNullValue>(literal.objectFields.single().value)
    }
}
