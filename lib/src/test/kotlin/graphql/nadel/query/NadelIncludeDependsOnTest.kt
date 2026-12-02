package graphql.nadel.query

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class NadelIncludeDependsOnTest {
    @Test
    fun `compound conditions retain structural equality and hashing`() {
        // Given
        val include = NadelIncludeDependsOn.VariableTrue("include", NadelIncludeDependsOn.True)
        val skip = NadelIncludeDependsOn.VariableFalse("skip", NadelIncludeDependsOn.False)
        val first = NadelIncludeDependsOn.And(include, NadelIncludeDependsOn.Or(skip, NadelIncludeDependsOn.False))
        val second = first.copy(
            first = include.copy(),
            second = NadelIncludeDependsOn.Or(skip.copy(), NadelIncludeDependsOn.False),
        )

        // When
        val lookup = hashMapOf(first to "matched")[second]

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `copies recompute hashes from updated properties`() {
        // Given
        val include = NadelIncludeDependsOn.VariableTrue("include", null)
        val skip = NadelIncludeDependsOn.VariableFalse("skip", null)
        val and = NadelIncludeDependsOn.And(include, skip)
        val or = NadelIncludeDependsOn.Or(include, skip)

        // When
        val andCopy = and.copy(first = NadelIncludeDependsOn.False)
        val orCopy = or.copy(second = NadelIncludeDependsOn.True)
        val includeCopy = include.copy(name = "updated", default = NadelIncludeDependsOn.True)
        val skipCopy = skip.copy(name = "updated", default = NadelIncludeDependsOn.False)

        // Then
        assertEquals(31 * NadelIncludeDependsOn.False.hashCode() + skip.hashCode(), andCopy.hashCode())
        assertEquals(31 * include.hashCode() + NadelIncludeDependsOn.True.hashCode(), orCopy.hashCode())
        assertEquals(31 * "updated".hashCode() + NadelIncludeDependsOn.True.hashCode(), includeCopy.hashCode())
        assertEquals(31 * "updated".hashCode() + NadelIncludeDependsOn.False.hashCode(), skipCopy.hashCode())
        assertEquals(31 * "include".hashCode(), include.hashCode())
        assertEquals(31 * "skip".hashCode(), skip.hashCode())
        assertNotEquals(and, andCopy)
        assertNotEquals(or, orCopy)
        assertNotEquals(include, includeCopy)
        assertNotEquals(skip, skipCopy)
    }

    @Test
    fun `hash collisions do not make different condition trees equal`() {
        // Given
        val first = NadelIncludeDependsOn.And(NadelIncludeDependsOn.VariableTrue("Aa", null), NadelIncludeDependsOn.False)
        val second = NadelIncludeDependsOn.And(NadelIncludeDependsOn.VariableTrue("BB", null), NadelIncludeDependsOn.False)

        // When
        val lookup = hashMapOf(first to "first", second to "second")

        // Then
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, second)
        assertEquals(2, lookup.size)
        assertEquals("first", lookup[first])
        assertEquals("second", lookup[second])
    }

    @Test
    fun `condition kinds remain distinct despite matching hashes`() {
        // Given
        val include = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.False)
        val skip = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.False)
        val and = NadelIncludeDependsOn.And(include, skip)
        val or = NadelIncludeDependsOn.Or(include, skip)
        val conditions = listOf(include, skip, and, or)

        // When
        val lookup = conditions.withIndex().associate { it.value to it.index }

        // Then
        assertEquals(include.hashCode(), skip.hashCode())
        assertEquals(and.hashCode(), or.hashCode())
        assertEquals(4, lookup.size)
        assertEquals(listOf(0, 1, 2, 3), conditions.map { lookup[it] })
    }

    @Test
    fun `cached conditions preserve evaluation and defaults`() {
        // Given
        val condition = NadelIncludeDependsOn.And(
            NadelIncludeDependsOn.VariableTrue("include", NadelIncludeDependsOn.True),
            NadelIncludeDependsOn.Or(
                NadelIncludeDependsOn.VariableFalse("skip", NadelIncludeDependsOn.False),
                NadelIncludeDependsOn.VariableTrue("override", NadelIncludeDependsOn.False),
            ),
        )
        val variables = listOf(
            emptyMap(),
            mapOf("include" to false, "skip" to false, "override" to false),
            mapOf("include" to true, "skip" to false, "override" to false),
            mapOf("include" to true, "skip" to true, "override" to false),
            mapOf("include" to true, "skip" to true, "override" to true),
        )

        // When
        val results = variables.map(condition::evaluate)

        // Then
        assertEquals(listOf(true, false, true, false, true), results)
    }
}
