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
    graphql.nadel.tests.next.update<EagerFieldSharingDeferredNamespaceTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class EagerFieldSharingDeferredNamespaceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query Jif45Direct($issueKey: String!, $cloudId: ID!) {
     *     jira {
     *         issueByKey(key: $issueKey, cloudId: $cloudId) {
     *             key
     *         }
     *     }
     *     ...Deferred @defer(label: "Probe")
     * }
     * 
     * fragment Deferred on Query {
     *     jira {
     *         issueByKey(key: $issueKey, cloudId: $cloudId) {
     *             issueId
     *         }
     *     }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "issueKey": "PERFP50MD6-1006",
     *   "cloudId": "0e423c29-620a-411b-b342-e69579256785"
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "jira",
                query = """
                | query Jif45Direct(${'$'}v0: String!, ${'$'}v1: ID!) {
                |   ... @defer(label: "Probe") {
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
                |   "v0": "PERFP50MD6-1006",
                |   "v1": "0e423c29-620a-411b-b342-e69579256785"
                | }
                """.trimMargin(),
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
                    |       "label": "Probe",
                    |       "data": {
                    |         "jira": {
                    |           "issueByKey": {
                    |             "issueId": "12021"
                    |           }
                    |         }
                    |       }
                    |     }
                    |   ]
                    | }
                    """.trimMargin(),
                ),
            ),
            ExpectedServiceCall(
                service = "jira",
                query = """
                | query Jif45Direct(${'$'}v0: String!, ${'$'}v1: ID!) {
                |   jira {
                |     issueByKey(cloudId: ${'$'}v1, key: ${'$'}v0) {
                |       key
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "PERFP50MD6-1006",
                |   "v1": "0e423c29-620a-411b-b342-e69579256785"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "jira": {
                |       "issueByKey": {
                |         "key": "PERFP50MD6-1006"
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
     *         "key": "PERFP50MD6-1006",
     *         "issueId": "12021"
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
            |         "key": "PERFP50MD6-1006"
            |       }
            |     }
            |   },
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
                |       "label": "Probe",
                |       "data": {
                |         "jira": {
                |           "issueByKey": {
                |             "issueId": "12021"
                |           }
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}
