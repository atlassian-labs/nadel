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
    graphql.nadel.tests.next.update<InheritedDeferFragmentsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class InheritedDeferFragmentsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query InheritedDeferFragments {
     *     ...NamedOuter @defer(label: "namedNamed")
     *     ...NamedInlineOuter @defer(label: "namedInline")
     *     ... @defer(label: "inlineNamed") {
     *         ...NamedInner
     *     }
     *     ... @defer(label: "inlineInline") {
     *         ... on Query {
     *             inlineInline: item {
     *                 id
     *             }
     *         }
     *     }
     * }
     * fragment NamedOuter on Query {
     *     ...NamedNamedInner
     * }
     * fragment NamedNamedInner on Query {
     *     namedNamed: item {
     *         id
     *     }
     * }
     * fragment NamedInlineOuter on Query {
     *     ... on Query {
     *         namedInline: item {
     *             id
     *         }
     *     }
     * }
     * fragment NamedInner on Query {
     *     inlineNamed: item {
     *         id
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
                | query InheritedDeferFragments {
                |   ... @defer(label: "inlineInline") {
                |     inlineInline: item {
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
                    |       "label": "inlineInline",
                    |       "data": {
                    |         "inlineInline": {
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
                | query InheritedDeferFragments {
                |   ... @defer(label: "inlineNamed") {
                |     inlineNamed: item {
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
                    |       "label": "inlineNamed",
                    |       "data": {
                    |         "inlineNamed": {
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
                | query InheritedDeferFragments {
                |   ... @defer(label: "namedInline") {
                |     namedInline: item {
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
                    |       "label": "namedInline",
                    |       "data": {
                    |         "namedInline": {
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
                | query InheritedDeferFragments {
                |   ... @defer(label: "namedNamed") {
                |     namedNamed: item {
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
                    |       "label": "namedNamed",
                    |       "data": {
                    |         "namedNamed": {
                    |           "id": "1"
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
     *     "namedNamed": {
     *       "id": "1"
     *     },
     *     "namedInline": {
     *       "id": "1"
     *     },
     *     "inlineInline": {
     *       "id": "1"
     *     },
     *     "inlineNamed": {
     *       "id": "1"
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
                |       "label": "inlineNamed",
                |       "data": {
                |         "inlineNamed": {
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
                |       "label": "inlineInline",
                |       "data": {
                |         "inlineInline": {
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
                |       "label": "namedInline",
                |       "data": {
                |         "namedInline": {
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
                |       "label": "namedNamed",
                |       "data": {
                |         "namedNamed": {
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
