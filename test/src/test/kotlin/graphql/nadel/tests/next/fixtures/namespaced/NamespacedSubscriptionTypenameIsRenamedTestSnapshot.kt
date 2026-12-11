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
    graphql.nadel.tests.next.update<NamespacedSubscriptionTypenameIsRenamedTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedSubscriptionTypenameIsRenamedTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * subscription {
     *   commentsApi {
     *     __typename
     *     onCommentUpdated(id: "C1") {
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
            )

    /**
     * ```json
     * {
     *   "data": {
     *     "commentsApi": {
     *       "__typename": "CommentsApi",
     *       "onCommentUpdated": {
     *         "id": "comments: subscription ($v0:ID){commentsApi{__typename
     * onCommentUpdated(id:$v0){id}}}"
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
            |       "onCommentUpdated": {
            |         "id": "comments: subscription (${'$'}v0:ID){commentsApi{__typename onCommentUpdated(id:${'$'}v0){id}}}"
            |       }
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
