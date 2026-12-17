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
    graphql.nadel.tests.next.update<DeferredGroupWithOverlappingEagerFieldTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DeferredGroupWithOverlappingEagerFieldTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query DeferredGroupWithOverlappingEagerField($deferDetails: Boolean!) {
     *     item {
     *         id
     *     }
     *     ... @defer(if: $deferDetails, label: "details") {
     *         item {
     *             name
     *         }
     *         status
     *     }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "deferDetails": true
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "items",
                query = """
                | query DeferredGroupWithOverlappingEagerField {
                |   ... @defer(label: "details") {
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
                    |       "label": "details",
                    |       "data": {
                    |         "item": {
                    |           "name": "Item"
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
                | query DeferredGroupWithOverlappingEagerField {
                |   ... @defer(label: "details") {
                |     status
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
                    |       "label": "details",
                    |       "data": {
                    |         "status": "ready"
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
                | query DeferredGroupWithOverlappingEagerField {
                |   item {
                |     id
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "item": {
                |       "id": "item-1"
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
     *     "item": {
     *       "id": "item-1",
     *       "name": "Item"
     *     },
     *     "status": "ready"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "item": {
            |       "id": "item-1"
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
                |       "label": "details",
                |       "data": {
                |         "item": {
                |           "name": "Item"
                |         },
                |         "status": "ready"
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}
