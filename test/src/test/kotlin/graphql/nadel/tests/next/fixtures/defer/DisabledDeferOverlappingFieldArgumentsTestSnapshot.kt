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
    graphql.nadel.tests.next.update<DisabledDeferOverlappingFieldArgumentsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DisabledDeferOverlappingFieldArgumentsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query DisabledDeferOverlappingFieldArguments($deferItems: Boolean!) {
     *     aliasedCatalog: catalog {
     *         ...Items @defer(if: $deferItems, label: "items")
     *         items(filter: { active: true }) @skip(if: $deferItems) {
     *             page(size: 10) {
     *                 totalCount
     *             }
     *         }
     *     }
     * }
     *
     * fragment Items on Catalog {
     *     items(filter: { active: true }) {
     *         page(size: 10) {
     *             totalCount
     *         }
     *     }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "deferItems": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "catalog",
                query = """
                | query DisabledDeferOverlappingFieldArguments(${'$'}v0: Int, ${'$'}v1: ItemFilter) {
                |   aliasedCatalog: catalog {
                |     items(filter: ${'$'}v1) {
                |       page(size: ${'$'}v0) {
                |         totalCount
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": 10,
                |   "v1": {
                |     "active": true
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "aliasedCatalog": {
                |       "items": {
                |         "page": {
                |           "totalCount": 1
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
     *     "aliasedCatalog": {
     *       "items": {
     *         "page": {
     *           "totalCount": 1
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
            |     "aliasedCatalog": {
            |       "items": {
            |         "page": {
            |           "totalCount": 1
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
