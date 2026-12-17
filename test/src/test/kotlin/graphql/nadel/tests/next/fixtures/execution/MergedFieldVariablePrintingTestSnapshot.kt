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
    graphql.nadel.tests.next.update<MergedFieldVariablePrintingTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class MergedFieldVariablePrintingTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query MergedFieldVariables($issueKey: String!, $cloudId: ID!) {
     *     jira {
     *         issueByKey(key: $issueKey, cloudId: $cloudId) {
     *             key
     *         }
     *     }
     *     ... @defer(label: "details") {
     *         jira {
     *             issueByKey(key: $issueKey, cloudId: $cloudId) {
     *                 issueId
     *             }
     *         }
     *     }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "issueKey": "TEST-1",
     *   "cloudId": "cloud-1"
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "jira",
                query = """
                | query MergedFieldVariables(${'$'}v0: String!, ${'$'}v1: ID!) {
                |   jira {
                |     issueByKey(cloudId: ${'$'}v1, key: ${'$'}v0) {
                |       key
                |     }
                |   }
                |   ... @defer(label: "details") {
                |     jira {
                |       issueByKey(cloudId: ${'$'}v1, key: ${'$'}v0) {
                |         issueId
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "TEST-1",
                |   "v1": "cloud-1"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "jira": {
                |       "issueByKey": {
                |         "key": "TEST-1",
                |         "issueId": "issue-1"
                |       }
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
     *     "jira": {
     *       "issueByKey": {
     *         "key": "TEST-1",
     *         "issueId": "issue-1"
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
            |     "jira": {
            |       "issueByKey": {
            |         "key": "TEST-1",
            |         "issueId": "issue-1"
            |       }
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
