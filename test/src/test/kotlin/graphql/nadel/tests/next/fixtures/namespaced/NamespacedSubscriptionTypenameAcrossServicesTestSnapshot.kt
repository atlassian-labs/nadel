// @formatter:off
package graphql.nadel.tests.next.fixtures.namespaced

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<NamespacedSubscriptionTypenameAcrossServicesTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedSubscriptionTypenameAcrossServicesTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * subscription {
     *   commentsApi {
     *     __typename
     *     onReactionAdded(id: "R1") {
     *       id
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
                service = "__introspection",
                query = """
                | subscription {
                |   commentsApi {
                |     __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "commentsApi": {
                |       "__typename": "CommentsApi"
                |     }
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
     *     "commentsApi": {
     *       "__typename": "CommentsApi",
     *       "onReactionAdded": {
     *         "id": "reactions: subscription ($v0:ID){commentsApi{onReactionAdded(id:$v0){id}}}"
     *       }
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "commentsApi": {
            |       "__typename": "CommentsApi",
            |       "onReactionAdded": {
            |         "id": "reactions: subscription (${'$'}v0:ID){commentsApi{onReactionAdded(id:${'$'}v0){id}}}"
            |       }
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
