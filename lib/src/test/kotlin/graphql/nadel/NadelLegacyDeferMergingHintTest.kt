package graphql.nadel

import graphql.nadel.hints.NadelLegacyDeferMergingHint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@Deprecated("Legacy defer compatibility coverage")
class NadelLegacyDeferMergingHintTest {
    @Test
    fun `legacy defer merging is disabled by default`() {
        // Given
        val hints = NadelExecutionHints.newHints().build()

        // When
        val enabled = hints.legacyDeferMerging()

        // Then
        assertEquals(false, enabled)
    }

    @Test
    fun `copying hints preserves legacy defer merging`() {
        // Given
        val flag = NadelLegacyDeferMergingHint { true }
        val hints = NadelExecutionHints.newHints().legacyDeferMerging(flag).build()

        // When
        val copy = hints.toBuilder().build()
        val overridden = hints.toBuilder().legacyDeferMerging { false }.build()

        // Then
        assertSame(flag, copy.legacyDeferMerging)
        assertEquals(true, copy.legacyDeferMerging())
        assertEquals(false, overridden.legacyDeferMerging())
    }
}
