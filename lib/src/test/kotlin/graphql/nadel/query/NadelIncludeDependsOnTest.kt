package graphql.nadel.query

import graphql.nadel.query.error.NadelMissingDirectiveVariableError
import graphql.nadel.query.error.NadelNullDirectiveArgumentError
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

class NadelIncludeDependsOnTest {
    @TestFactory
    fun `not inverts evaluation and preserves defaults`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelIncludeDependsOn,
            val expected: List<Boolean>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val variables = listOf(
                emptyMap(),
                mapOf("include" to true, "skip" to false),
                mapOf("include" to true, "skip" to true),
                mapOf("include" to false, "skip" to false),
                mapOf("include" to false, "skip" to true),
            )

            // When
            val inverted = testCase.input.not()
            val results = variables.map(inverted::evaluate)

            // Then
            assertEquals(testCase.expected, results)
            assertSame(testCase.input, inverted.not())
        }

        val include = NadelIncludeDependsOn.VariableTrue(name = "include", default = NadelIncludeDependsOn.True)
        val skip = NadelIncludeDependsOn.VariableFalse(name = "skip", default = NadelIncludeDependsOn.False)
        return listOf(
            TestCase(
                name = "constant true",
                input = NadelIncludeDependsOn.True,
                expected = listOf(false, false, false, false, false),
            ),
            TestCase(
                name = "constant false",
                input = NadelIncludeDependsOn.False,
                expected = listOf(true, true, true, true, true),
            ),
            TestCase(
                name = "include with a true default",
                input = include,
                expected = listOf(false, false, false, true, true),
            ),
            TestCase(
                name = "include with a false default",
                input = include.copy(default = NadelIncludeDependsOn.False),
                expected = listOf(true, false, false, true, true),
            ),
            TestCase(
                name = "skip with a false default",
                input = skip,
                expected = listOf(false, false, true, false, true),
            ),
            TestCase(
                name = "skip with a true default",
                input = skip.copy(default = NadelIncludeDependsOn.True),
                expected = listOf(true, false, true, false, true),
            ),
            TestCase(
                name = "and",
                input = NadelIncludeDependsOn.And(first = include, second = skip),
                expected = listOf(false, false, true, true, true),
            ),
            TestCase(
                name = "or",
                input = NadelIncludeDependsOn.Or(first = include, second = skip),
                expected = listOf(false, false, false, false, true),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `not simplifies constants`() {
        // Given
        val alwaysIncluded = NadelIncludeDependsOn.True
        val alwaysExcluded = NadelIncludeDependsOn.False

        // When
        val invertedTrue = alwaysIncluded.not()
        val invertedFalse = alwaysExcluded.not()

        // Then
        assertSame(NadelIncludeDependsOn.False, invertedTrue)
        assertSame(NadelIncludeDependsOn.True, invertedFalse)
    }

    @Test
    fun `not preserves missing and null variable errors`() {
        // Given
        val withoutDefault = NadelIncludeDependsOn.VariableTrue(name = "condition", default = null).not()
        val withDefault = NadelIncludeDependsOn.VariableTrue(name = "condition", default = NadelIncludeDependsOn.True).not()

        // When
        val missing = assertFailsWith<NadelMissingDirectiveVariableError> {
            withoutDefault.evaluate(emptyMap())
        }
        val explicitNull = assertFailsWith<NadelNullDirectiveArgumentError> {
            withDefault.evaluate(mapOf("condition" to null))
        }

        // Then
        assertEquals("condition", missing.variableName)
        assertEquals("condition", explicitNull.variableName)
    }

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

    @TestFactory
    fun `explicit null is rejected instead of using a variable default`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelIncludeDependsOn.Variable,
        )

        fun execute(testCase: TestCase) {
            // Given
            val variables = mapOf("condition" to null)

            // When
            val error = assertFailsWith<NadelNullDirectiveArgumentError> {
                testCase.input.evaluate(variables)
            }

            // Then
            assertEquals("condition", error.variableName)
            assertEquals(
                mapOf(
                    "message" to "Variable '\$condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
                    "extensions" to mapOf("classification" to "NadelNullDirectiveArgumentError"),
                ),
                error.toSpecification(),
            )
        }

        return listOf(
            TestCase(
                name = "include without a default",
                input = NadelIncludeDependsOn.VariableTrue("condition", null),
            ),
            TestCase(
                name = "skip without a default",
                input = NadelIncludeDependsOn.VariableFalse("condition", null),
            ),
            TestCase(
                name = "include with a true default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.True),
            ),
            TestCase(
                name = "skip with a true default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.True),
            ),
            TestCase(
                name = "include with a false default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.False),
            ),
            TestCase(
                name = "skip with a false default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.False),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `missing variables without defaults produce directive errors`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelIncludeDependsOn.Variable,
        )

        fun execute(testCase: TestCase) {
            // Given
            val variables = emptyMap<String, Any?>()

            // When
            val error = assertFailsWith<NadelMissingDirectiveVariableError> {
                testCase.input.evaluate(variables)
            }

            // Then
            assertEquals("condition", error.variableName)
            assertEquals(
                mapOf(
                    "message" to "Variable '\$condition' was not provided and has no default value for non-null directive argument 'if' of type 'Boolean!'.",
                    "extensions" to mapOf("classification" to "NadelMissingDirectiveVariableError"),
                ),
                error.toSpecification(),
            )
        }

        return listOf(
            TestCase(
                name = "include",
                input = NadelIncludeDependsOn.VariableTrue("condition", null),
            ),
            TestCase(
                name = "skip",
                input = NadelIncludeDependsOn.VariableFalse("condition", null),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `omitted variables use their declared defaults`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelIncludeDependsOn.Variable,
            val expected: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            val variables = emptyMap<String, Any?>()

            // When
            val result = testCase.input.evaluate(variables)

            // Then
            assertEquals(testCase.expected, result)
        }

        return listOf(
            TestCase(
                name = "include with a true default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.True),
                expected = true,
            ),
            TestCase(
                name = "skip with a true default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.True),
                expected = false,
            ),
            TestCase(
                name = "include with a false default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.False),
                expected = false,
            ),
            TestCase(
                name = "skip with a false default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.False),
                expected = true,
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `supplied booleans override declared defaults`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: NadelIncludeDependsOn.Variable,
            val expected: List<Boolean>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val values = listOf(true, false)

            // When
            val results = values.map { value ->
                testCase.input.evaluate(mapOf("condition" to value))
            }

            // Then
            assertEquals(testCase.expected, results)
        }

        return listOf(
            TestCase(
                name = "include without a default",
                input = NadelIncludeDependsOn.VariableTrue("condition", null),
                expected = listOf(true, false),
            ),
            TestCase(
                name = "skip without a default",
                input = NadelIncludeDependsOn.VariableFalse("condition", null),
                expected = listOf(false, true),
            ),
            TestCase(
                name = "include with a true default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.True),
                expected = listOf(true, false),
            ),
            TestCase(
                name = "skip with a true default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.True),
                expected = listOf(false, true),
            ),
            TestCase(
                name = "include with a false default",
                input = NadelIncludeDependsOn.VariableTrue("condition", NadelIncludeDependsOn.False),
                expected = listOf(true, false),
            ),
            TestCase(
                name = "skip with a false default",
                input = NadelIncludeDependsOn.VariableFalse("condition", NadelIncludeDependsOn.False),
                expected = listOf(false, true),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }
}
