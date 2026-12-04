// @formatter:off
package graphql.nadel.tests.next.fixtures.skipInclude

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<DirectiveConditionDefaultsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DirectiveConditionDefaultsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query(
     *   $defaultTrue: Boolean = true
     *   $defaultFalse: Boolean = false
     *   $suppliedTrue: Boolean = false
     *   $suppliedFalse: Boolean = true
     * ) {
     *   always: echo
     *   includeDefaultTrue: echo @include(if: $defaultTrue)
     *   includeDefaultFalse: echo @include(if: $defaultFalse)
     *   skipDefaultTrue: echo @skip(if: $defaultTrue)
     *   skipDefaultFalse: echo @skip(if: $defaultFalse)
     *   includeSuppliedTrue: echo @include(if: $suppliedTrue)
     *   includeSuppliedFalse: echo @include(if: $suppliedFalse)
     *   skipSuppliedTrue: echo @skip(if: $suppliedTrue)
     *   skipSuppliedFalse: echo @skip(if: $suppliedFalse)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "suppliedTrue": true,
     *   "suppliedFalse": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   always: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "always": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   includeDefaultTrue: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "includeDefaultTrue": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   includeSuppliedTrue: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "includeSuppliedTrue": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   skipDefaultFalse: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "skipDefaultFalse": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   skipSuppliedFalse: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "skipSuppliedFalse": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "always": "value",
     *     "includeDefaultTrue": "value",
     *     "skipDefaultFalse": "value",
     *     "includeSuppliedTrue": "value",
     *     "skipSuppliedFalse": "value"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "always": "value",
            |     "includeDefaultTrue": "value",
            |     "skipDefaultFalse": "value",
            |     "includeSuppliedTrue": "value",
            |     "skipSuppliedFalse": "value"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
