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
    graphql.nadel.tests.next.update<DeferredGroupWithEagerMemberNewFactoryLegacyBehaviorTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DeferredGroupWithEagerMemberNewFactoryLegacyBehaviorTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query DeferredGroupWithEagerMember {
     *     ... @defer(label: "redux") {
     *         jiraRedux: jira {
     *             id
     *         }
     *         me {
     *             id
     *         }
     *     }
     *     me {
     *         name
     *     }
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
                service = "accounts",
                query = """
                | query DeferredGroupWithEagerMember {
                |   ... @defer(label: "redux") {
                |     me {
                |       id
                |       name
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
                    |       "label": "redux",
                    |       "data": {
                    |         "me": {
                    |           "id": "user-1",
                    |           "name": "Test User"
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
                | query DeferredGroupWithEagerMember {
                |   ... @defer(label: "redux") {
                |     jiraRedux: jira {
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
                    |       "label": "redux",
                    |       "data": {
                    |         "jiraRedux": {
                    |           "id": "issue-1"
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
     *     "jiraRedux": {
     *       "id": "issue-1"
     *     },
     *     "me": {
     *       "id": "user-1",
     *       "name": "Test User"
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
                |       "label": "redux",
                |       "data": {
                |         "jiraRedux": {
                |           "id": "issue-1"
                |         },
                |         "me": {
                |           "id": "user-1",
                |           "name": "Test User"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}
