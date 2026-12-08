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
    graphql.nadel.tests.next.update<DisabledDeferOverlappingNamespaceTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DisabledDeferOverlappingNamespaceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query DisabledDeferOverlappingNamespace($deferLayout: Boolean!) {
     *     ...Layout @defer(if: $deferLayout, label: "layout")
     *     jira {
     *         issueByKey {
     *             id
     *             project {
     *                 name
     *             }
     *         }
     *     }
     * }
     *
     * fragment Layout on Query {
     *     jira {
     *         issueByKey {
     *             id
     *             canBeExported
     *             fields {
     *                 fieldId
     *                 fieldConfig {
     *                     isEditable
     *                 }
     *             }
     *             project {
     *                 key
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
     *   "deferLayout": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "jira",
                query = """
                | query DisabledDeferOverlappingNamespace {
                |   jira {
                |     issueByKey {
                |       canBeExported
                |       fields {
                |         fieldConfig {
                |           isEditable
                |         }
                |         fieldId
                |       }
                |       id
                |       project {
                |         key
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "jira": {
                |       "issueByKey": {
                |         "id": "issue-1",
                |         "canBeExported": true,
                |         "fields": [
                |           {
                |             "fieldId": "description",
                |             "fieldConfig": {
                |               "isEditable": true
                |             }
                |           }
                |         ],
                |         "project": {
                |           "key": "PROJ"
                |         }
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "jira",
                query = """
                | query DisabledDeferOverlappingNamespace {
                |   jira {
                |     issueByKey {
                |       id
                |       project {
                |         name
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "jira": {
                |       "issueByKey": {
                |         "id": "issue-1",
                |         "project": {
                |           "name": "Project"
                |         }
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
     *         "id": "issue-1",
     *         "canBeExported": true,
     *         "fields": [
     *           {
     *             "fieldId": "description",
     *             "fieldConfig": {
     *               "isEditable": true
     *             }
     *           }
     *         ],
     *         "project": {
     *           "key": "PROJ",
     *           "name": "Project"
     *         }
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
            |         "id": "issue-1",
            |         "canBeExported": true,
            |         "fields": [
            |           {
            |             "fieldId": "description",
            |             "fieldConfig": {
            |               "isEditable": true
            |             }
            |           }
            |         ],
            |         "project": {
            |           "key": "PROJ",
            |           "name": "Project"
            |         }
            |       }
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
