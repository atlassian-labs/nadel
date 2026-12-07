// @formatter:off
package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<ReusedConditionalDeferFragmentTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class ReusedConditionalDeferFragmentTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query ReusedConditionalDeferFragment($deferInner: Boolean!) {
     *     ... @defer(label: "first") {
     *         ...Shared
     *     }
     *     ... @defer(label: "second") {
     *         ...Shared
     *     }
     * }
     * fragment Shared on Query {
     *     ... @defer(if: $deferInner) {
     *         item @skip(if: $deferInner) {
     *             id
     *         }
     *     }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "deferInner": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "items",
                query = """
                | query ReusedConditionalDeferFragment {
                |   ... @defer(label: "first") {
                |     item {
                |       id
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {},
                |   "hasNext": true
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                    """
                    | {
                    |   "hasNext": false,
                    |   "incremental": [
                    |     {
                    |       "path": [],
                    |       "label": "first",
                    |       "data": {
                    |         "item": {
                    |           "id": "1"
                    |         }
                    |       }
                    |     }
                    |   ]
                    | }
                    """.trimMargin(),
                ),
            ),
            ExpectedServiceCall(
                service = "items",
                query = """
                | query ReusedConditionalDeferFragment {
                |   ... @defer(label: "second") {
                |     item {
                |       id
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {},
                |   "hasNext": true
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                    """
                    | {
                    |   "hasNext": false,
                    |   "incremental": [
                    |     {
                    |       "path": [],
                    |       "label": "second",
                    |       "data": {
                    |         "item": {
                    |           "id": "1"
                    |         }
                    |       }
                    |     }
                    |   ]
                    | }
                    """.trimMargin(),
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "item": {
     *       "id": "1"
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {},
            |   "hasNext": true
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
                """
                | {
                |   "hasNext": false,
                |   "incremental": [
                |     {
                |       "path": [],
                |       "label": "second",
                |       "data": {
                |         "item": {
                |           "id": "1"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
                """
                | {
                |   "hasNext": true,
                |   "incremental": [
                |     {
                |       "path": [],
                |       "label": "first",
                |       "data": {
                |         "item": {
                |           "id": "1"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}
