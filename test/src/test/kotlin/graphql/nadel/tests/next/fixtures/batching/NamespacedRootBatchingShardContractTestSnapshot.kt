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
    graphql.nadel.tests.next.update<NamespacedRootBatchingOpaqueShardTargetsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingOpaqueShardTargetsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   ambiguous: service { issue(cloudId: "ambiguous") }
     *   alsoAmbiguous: service { issue(cloudId: "ambiguous") }
     *   free: service { issue }
     *   flatFree: service_issue
     *   bound: service { issue(cloudId: "one") }
     *   flatBound: service_issue(cloudId: "one")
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
                | query (${'$'}v0: String) {
                |   alsoAmbiguous: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "ambiguous"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "alsoAmbiguous": {
                |       "issue": "ambiguous"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: String) {
                |   ambiguous: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "ambiguous"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "ambiguous": {
                |       "issue": "ambiguous"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String) {
                |   rename__flatBound__issue: issue(cloudId: ${'$'}v1)
                |   bound: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "bound": {
                |       "issue": "one"
                |     },
                |     "rename__flatBound__issue": "one"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   rename__flatFree__issue: issue
                |   free: service {
                |     issue
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "free": {
                |       "issue": "unsharded"
                |     },
                |     "rename__flatFree__issue": "unsharded"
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
     *     "ambiguous": {
     *       "issue": "ambiguous"
     *     },
     *     "alsoAmbiguous": {
     *       "issue": "ambiguous"
     *     },
     *     "free": {
     *       "issue": "unsharded"
     *     },
     *     "flatFree": "unsharded",
     *     "bound": {
     *       "issue": "one"
     *     },
     *     "flatBound": "one"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "ambiguous": {
            |       "issue": "ambiguous"
            |     },
            |     "alsoAmbiguous": {
            |       "issue": "ambiguous"
            |     },
            |     "free": {
            |       "issue": "unsharded"
            |     },
            |     "flatFree": "unsharded",
            |     "bound": {
            |       "issue": "one"
            |     },
            |     "flatBound": "one"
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
public class NamespacedRootBatchingDisabledSkipsChildShardHookTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue }
     *   second: service { issue }
     *   flatOne: service_issue
     *   flatTwo: service_issue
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
                | {
                |   first: service {
                |     issue
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "unsharded"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   rename__flatOne__issue: issue
                |   rename__flatTwo__issue: issue
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "unsharded",
                |     "rename__flatTwo__issue": "unsharded"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   second: service {
                |     issue
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "unsharded"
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
     *       "issue": "unsharded"
     *     },
     *     "second": {
     *       "issue": "unsharded"
     *     },
     *     "flatOne": "unsharded",
     *     "flatTwo": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "issue": "unsharded"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     },
            |     "flatOne": "unsharded",
            |     "flatTwo": "unsharded"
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
public class NamespacedRootBatchingInheritedRoutingArgumentsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service(cloudId: "one") { issue }
     *   second: service(cloudId: "one") { issue }
     *   other: service(cloudId: "two") { issue }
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
                | query (${'$'}v0: String) {
                |   other: service(cloudId: ${'$'}v0) {
                |     issue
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
                |     "other": {
                |       "issue": "two"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String) {
                |   rename__flat__issue: issue(cloudId: ${'$'}v2)
                |   first: service(cloudId: ${'$'}v0) {
                |     issue
                |   }
                |   second: service(cloudId: ${'$'}v1) {
                |     issue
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
                |     "rename__flat__issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flat": "one",
     *     "other": {
     *       "issue": "two"
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "issue": "one"
            |     },
            |     "second": {
            |       "issue": "one"
            |     },
            |     "flat": "one",
            |     "other": {
            |       "issue": "two"
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
