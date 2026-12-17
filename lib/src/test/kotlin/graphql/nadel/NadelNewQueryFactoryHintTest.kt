package graphql.nadel

import graphql.nadel.hints.NadelNewQueryFactoryHint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NadelNewQueryFactoryHintTest {
    @Test
    fun `new query factory is disabled by default`() {
        // Given
        val hints = NadelExecutionHints.newHints().build()

        // When
        val enabled = hints.newQueryFactory()

        // Then
        assertEquals(false, enabled)
    }

    @Test
    fun `copying hints preserves the factory hint`() {
        // Given
        val flag = NadelNewQueryFactoryHint { true }
        val hints = NadelExecutionHints.newHints().newQueryFactory(flag).build()

        // When
        val copy = hints.toBuilder().build()
        val overridden = hints.toBuilder().newQueryFactory { false }.build()

        // Then
        assertSame(flag, copy.newQueryFactory)
        assertEquals(true, copy.newQueryFactory())
        assertEquals(false, overridden.newQueryFactory())
    }

    @Test
    fun `the hint is evaluated when invoked`() {
        // Given
        var enabled = false
        val hints = NadelExecutionHints.newHints().newQueryFactory { enabled }.build()

        // When
        val first = hints.newQueryFactory()
        enabled = true
        val second = hints.newQueryFactory()

        // Then
        assertEquals(false, first)
        assertEquals(true, second)
    }
}
