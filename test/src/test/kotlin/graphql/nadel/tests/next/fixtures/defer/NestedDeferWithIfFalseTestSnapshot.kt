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
    graphql.nadel.tests.next.update<NestedDeferWithIfFalseTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NestedDeferWithIfFalseTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query NestedDeferWithIfFalse($deferInner: Boolean!) {
     *     ... @defer(label: "literalOuter") {
     *         ... @defer(if: false, label: "literalInner") {
     *             literal: item {
     *                 id
     *             }
     *         }
     *     }
     *     ... @defer(label: "variableOuter") {
     *         ... @defer(if: $deferInner, label: "variableInner") {
     *             variable: item @skip(if: $deferInner) {
     *                 name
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
     *   "deferInner": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "items",
                query = """
                | query NestedDeferWithIfFalse {
                |   ... @defer(label: "literalOuter") {
                |     literal: item {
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
                    |       "label": "literalOuter",
                    |       "data": {
                    |         "literal": {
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
                | query NestedDeferWithIfFalse {
                |   ... @defer(label: "variableOuter") {
                |     variable: item {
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
                    |       "label": "variableOuter",
                    |       "data": {
                    |         "variable": {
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
     *     "literal": {
     *       "id": "1"
     *     },
     *     "variable": {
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
                |       "label": "variableOuter",
                |       "data": {
                |         "variable": {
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
                |       "label": "literalOuter",
                |       "data": {
                |         "literal": {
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
