// @formatter:off
package graphql.nadel.tests.next.fixtures.execution

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<CompactedFieldsWithDifferentOutputTypesTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class CompactedFieldsWithDifferentOutputTypesTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query CompactedSelections {
     *   items(limit: 2) {
     *     __typename
     *     ... on FirstItem {
     *       id
     *       details {
     *         value
     *       }
     *     }
     *     ... on SecondItem {
     *       id
     *       details {
     *         value
     *       }
     *     }
     *   }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {}
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "items",
                query = """
                | query CompactedSelections(${'$'}v0: Int!) {
                |   items(limit: ${'$'}v0) {
                |     __typename
                |     ... on FirstItem {
                |       details {
                |         value
                |       }
                |       id
                |     }
                |     ... on SecondItem {
                |       details {
                |         value
                |       }
                |       id
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": 2
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "items": [
                |       {
                |         "__typename": "FirstItem",
                |         "id": "1",
                |         "details": {
                |           "value": "first"
                |         }
                |       },
                |       {
                |         "__typename": "SecondItem",
                |         "id": "2",
                |         "details": {
                |           "value": "second"
                |         }
                |       }
                |     ]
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
     *     "items": [
     *       {
     *         "__typename": "FirstItem",
     *         "id": "1",
     *         "details": {
     *           "value": "first"
     *         }
     *       },
     *       {
     *         "__typename": "SecondItem",
     *         "id": "2",
     *         "details": {
     *           "value": "second"
     *         }
     *       }
     *     ]
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "items": [
            |       {
            |         "__typename": "FirstItem",
            |         "id": "1",
            |         "details": {
            |           "value": "first"
            |         }
            |       },
            |       {
            |         "__typename": "SecondItem",
            |         "id": "2",
            |         "details": {
            |           "value": "second"
            |         }
            |       }
            |     ]
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
