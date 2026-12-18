// @formatter:off
package graphql.nadel.tests.next.fixtures.batching

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<NamespacedRootBatchingSharedNamespaceSearchNoneTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingSharedNamespaceSearchNoneTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") search(cloudId: "two") }
     *   second: service { issue(cloudId: "one") search(cloudId: "two") }
     *   flatIssue: service_issue(cloudId: "one")
     *   flatSearch: service_search(cloudId: "two")
     *   flatSearchAgain: service_search(cloudId: "two")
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
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String) {
                |   rename__flatIssue__issue: issue(cloudId: ${'$'}v2)
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     issue(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "one",
                |   "v2": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
                |     },
                |     "second": {
                |       "issue": "one"
                |     },
                |     "rename__flatIssue__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   first: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "search": "two"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   rename__flatSearchAgain__search: search(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatSearchAgain__search": "two"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   rename__flatSearch__search: search(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatSearch__search": "two"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   second: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "search": "two"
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
     *     "first": {
     *       "search": "two",
     *       "issue": "one"
     *     },
     *     "second": {
     *       "search": "two",
     *       "issue": "one"
     *     },
     *     "flatSearch": "two",
     *     "flatSearchAgain": "two",
     *     "flatIssue": "one"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "search": "two",
            |       "issue": "one"
            |     },
            |     "second": {
            |       "search": "two",
            |       "issue": "one"
            |     },
            |     "flatSearch": "two",
            |     "flatSearchAgain": "two",
            |     "flatIssue": "one"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingSharedNamespaceSearchNamespacesTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") search(cloudId: "two") }
     *   second: service { issue(cloudId: "one") search(cloudId: "two") }
     *   flatIssue: service_issue(cloudId: "one")
     *   flatSearch: service_search(cloudId: "two")
     *   flatSearchAgain: service_search(cloudId: "two")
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
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String) {
                |   rename__flatIssue__issue: issue(cloudId: ${'$'}v2)
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     issue(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "one",
                |   "v2": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
                |     },
                |     "second": {
                |       "issue": "one"
                |     },
                |     "rename__flatIssue__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   rename__flatSearchAgain__search: search(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatSearchAgain__search": "two"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   rename__flatSearch__search: search(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatSearch__search": "two"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String) {
                |   first: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     search(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two",
                |   "v1": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "search": "two"
                |     },
                |     "second": {
                |       "search": "two"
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
     *     "flatSearch": "two",
     *     "flatSearchAgain": "two",
     *     "first": {
     *       "issue": "one",
     *       "search": "two"
     *     },
     *     "second": {
     *       "issue": "one",
     *       "search": "two"
     *     },
     *     "flatIssue": "one"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "flatSearch": "two",
            |     "flatSearchAgain": "two",
            |     "first": {
            |       "issue": "one",
            |       "search": "two"
            |     },
            |     "second": {
            |       "issue": "one",
            |       "search": "two"
            |     },
            |     "flatIssue": "one"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingSharedNamespaceSearchRootsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") search(cloudId: "two") }
     *   second: service { issue(cloudId: "one") search(cloudId: "two") }
     *   flatIssue: service_issue(cloudId: "one")
     *   flatSearch: service_search(cloudId: "two")
     *   flatSearchAgain: service_search(cloudId: "two")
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
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String) {
                |   rename__flatIssue__issue: issue(cloudId: ${'$'}v2)
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     issue(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "one",
                |   "v2": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
                |     },
                |     "second": {
                |       "issue": "one"
                |     },
                |     "rename__flatIssue__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   first: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "search": "two"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String) {
                |   second: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "search": "two"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String) {
                |   rename__flatSearch__search: search(cloudId: ${'$'}v0)
                |   rename__flatSearchAgain__search: search(cloudId: ${'$'}v1)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two",
                |   "v1": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatSearch__search": "two",
                |     "rename__flatSearchAgain__search": "two"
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
     *     "first": {
     *       "search": "two",
     *       "issue": "one"
     *     },
     *     "second": {
     *       "search": "two",
     *       "issue": "one"
     *     },
     *     "flatIssue": "one",
     *     "flatSearch": "two",
     *     "flatSearchAgain": "two"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "search": "two",
            |       "issue": "one"
            |     },
            |     "second": {
            |       "search": "two",
            |       "issue": "one"
            |     },
            |     "flatIssue": "one",
            |     "flatSearch": "two",
            |     "flatSearchAgain": "two"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingSharedNamespaceSearchBothTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") search(cloudId: "two") }
     *   second: service { issue(cloudId: "one") search(cloudId: "two") }
     *   flatIssue: service_issue(cloudId: "one")
     *   flatSearch: service_search(cloudId: "two")
     *   flatSearchAgain: service_search(cloudId: "two")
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
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String) {
                |   rename__flatIssue__issue: issue(cloudId: ${'$'}v2)
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     issue(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "one",
                |   "v2": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
                |     },
                |     "second": {
                |       "issue": "one"
                |     },
                |     "rename__flatIssue__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String, ${'$'}v3: String) {
                |   rename__flatSearch__search: search(cloudId: ${'$'}v2)
                |   rename__flatSearchAgain__search: search(cloudId: ${'$'}v3)
                |   first: service {
                |     search(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     search(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two",
                |   "v1": "two",
                |   "v2": "two",
                |   "v3": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "search": "two"
                |     },
                |     "second": {
                |       "search": "two"
                |     },
                |     "rename__flatSearch__search": "two",
                |     "rename__flatSearchAgain__search": "two"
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
     *     "first": {
     *       "issue": "one",
     *       "search": "two"
     *     },
     *     "second": {
     *       "issue": "one",
     *       "search": "two"
     *     },
     *     "flatIssue": "one",
     *     "flatSearch": "two",
     *     "flatSearchAgain": "two"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "issue": "one",
            |       "search": "two"
            |     },
            |     "second": {
            |       "issue": "one",
            |       "search": "two"
            |     },
            |     "flatIssue": "one",
            |     "flatSearch": "two",
            |     "flatSearchAgain": "two"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingSharedNamespacePartialFailureTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service {
     *     broken: issue(cloudId: "one", fail: true)
     *     healthy: search(cloudId: "two")
     *   }
     *   second: service { issue(cloudId: "one") search(cloudId: "two") }
     *   flat: service_issue(cloudId: "one")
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
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: Boolean, ${'$'}v2: String, ${'$'}v3: String) {
                |   rename__flat__issue: issue(cloudId: ${'$'}v3)
                |   first: service {
                |     broken: issue(cloudId: ${'$'}v0, fail: ${'$'}v1)
                |   }
                |   second: service {
                |     issue(cloudId: ${'$'}v2)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": true,
                |   "v2": "one",
                |   "v3": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "errors": [
                |     {
                |       "message": "Issue lookup failed",
                |       "locations": [],
                |       "path": [
                |         "first",
                |         "broken"
                |       ],
                |       "extensions": {
                |         "classification": "DataFetchingException"
                |       }
                |     }
                |   ],
                |   "data": {
                |     "first": {
                |       "broken": null
                |     },
                |     "second": {
                |       "issue": "one"
                |     },
                |     "rename__flat__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "search",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String) {
                |   first: service {
                |     healthy: search(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     search(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "two",
                |   "v1": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "healthy": "two"
                |     },
                |     "second": {
                |       "search": "two"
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
     *   "errors": [
     *     {
     *       "message": "Issue lookup failed",
     *       "locations": [],
     *       "path": [
     *         "first",
     *         "broken"
     *       ],
     *       "extensions": {
     *         "classification": "DataFetchingException"
     *       }
     *     }
     *   ],
     *   "data": {
     *     "first": {
     *       "broken": null,
     *       "healthy": "two"
     *     },
     *     "second": {
     *       "issue": "one",
     *       "search": "two"
     *     },
     *     "flat": "one"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "errors": [
            |     {
            |       "message": "Issue lookup failed",
            |       "locations": [],
            |       "path": [
            |         "first",
            |         "broken"
            |       ],
            |       "extensions": {
            |         "classification": "DataFetchingException"
            |       }
            |     }
            |   ],
            |   "data": {
            |     "first": {
            |       "broken": null,
            |       "healthy": "two"
            |     },
            |     "second": {
            |       "issue": "one",
            |       "search": "two"
            |     },
            |     "flat": "one"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
