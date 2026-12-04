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
    graphql.nadel.tests.next.update<NullIncludeConditionWithFalseDefaultTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullIncludeConditionWithFalseDefaultTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean = false) {
     *   always: echo
     *   conditional: echo @include(if: $condition)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "condition": null
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            )

    /**
     * ```json
     * {
     *   "errors": [
     *     {
     *       "message": "Variable '$condition' supplied null for non-null directive argument 'if' of
     * type 'Boolean!'.",
     *       "extensions": {
     *         "classification": "NadelNullDirectiveArgumentError"
     *       }
     *     }
     *   ],
     *   "data": null
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "errors": [
            |     {
            |       "message": "Variable '${'$'}condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
            |       "extensions": {
            |         "classification": "NadelNullDirectiveArgumentError"
            |       }
            |     }
            |   ],
            |   "data": null
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
