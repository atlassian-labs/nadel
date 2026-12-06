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
    graphql.nadel.tests.next.update<SeparateDeferDeliveryGroupsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class SeparateDeferDeliveryGroupsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query SeparateDeferDeliveryGroups {
     *     ... @defer(label: "first") {
     *         item {
     *             id
     *         }
     *     }
     *     ...Second @defer(label: "second")
     *     ... @defer {
     *         unlabelled: item {
     *             id
     *         }
     *     }
     *     ... @defer {
     *         unlabelled: item {
     *             name
     *         }
     *     }
     * }
     * fragment Second on Query {
     *     item {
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
                service = "items",
                query = """
                | query SeparateDeferDeliveryGroups {
                |   ... @defer {
                |     unlabelled: item {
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
                    |       "data": {
                    |         "unlabelled": {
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
                | query SeparateDeferDeliveryGroups {
                |   ... @defer {
                |     unlabelled: item {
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
                    |       "data": {
                    |         "unlabelled": {
                    |           "name": "item"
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
                | query SeparateDeferDeliveryGroups {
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
                | query SeparateDeferDeliveryGroups {
                |   ... @defer(label: "second") {
                |     item {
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
                    |       "label": "second",
                    |       "data": {
                    |         "item": {
                    |           "name": "item"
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
     *       "id": "1",
     *       "name": "item"
     *     },
     *     "unlabelled": {
     *       "id": "1",
     *       "name": "item"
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
                |           "name": "item"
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
                |       "data": {
                |         "unlabelled": {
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
                |       "data": {
                |         "unlabelled": {
                |           "name": "item"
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
