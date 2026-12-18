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
    graphql.nadel.tests.next.update<NamespacedRootBatchingOptInRootsNoneNamespacesNoneTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingOptInRootsNoneNamespacesNoneTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsNoneNamespacesServiceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsNoneNamespacesGlobalTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsNoneNamespacesBothTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   "v1": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one",
     *     "first": {
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "flatOne": "one",
            |     "flatTwo": "one",
            |     "first": {
            |       "issue": "one"
            |     },
            |     "second": {
            |       "issue": "one"
            |     }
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
public class NamespacedRootBatchingOptInRootsServiceNamespacesNoneTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsServiceNamespacesServiceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsServiceNamespacesGlobalTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsServiceNamespacesBothTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   "v1": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one",
     *     "first": {
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "flatOne": "one",
            |     "flatTwo": "one",
            |     "first": {
            |       "issue": "one"
            |     },
            |     "second": {
            |       "issue": "one"
            |     }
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
public class NamespacedRootBatchingOptInRootsGlobalNamespacesNoneTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsGlobalNamespacesServiceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsGlobalNamespacesGlobalTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     },
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsGlobalNamespacesBothTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__issue": "one"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatTwo__issue": "one"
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
                |   "v1": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one",
     *     "first": {
     *       "issue": "one"
     *     },
     *     "second": {
     *       "issue": "one"
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "flatOne": "one",
            |     "flatTwo": "one",
            |     "first": {
            |       "issue": "one"
            |     },
            |     "second": {
            |       "issue": "one"
            |     }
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
public class NamespacedRootBatchingOptInRootsBothNamespacesNoneTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v1)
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
                |     "rename__flatOne__issue": "one",
                |     "rename__flatTwo__issue": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsBothNamespacesServiceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v1)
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
                |     "rename__flatOne__issue": "one",
                |     "rename__flatTwo__issue": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsBothNamespacesGlobalTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                |   first: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "issue": "one"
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
                |   second: service {
                |     issue(cloudId: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "issue": "one"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v0)
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v1)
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
                |     "rename__flatOne__issue": "one",
                |     "rename__flatTwo__issue": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingOptInRootsBothNamespacesBothTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue(cloudId: "one") }
     *   second: service { issue(cloudId: "one") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "one")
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
                | query (${'$'}v0: String, ${'$'}v1: String, ${'$'}v2: String, ${'$'}v3: String) {
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v2)
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v3)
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
                |   "v2": "one",
                |   "v3": "one"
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
                |     "rename__flatOne__issue": "one",
                |     "rename__flatTwo__issue": "one"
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
     *     "flatOne": "one",
     *     "flatTwo": "one"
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
            |     "flatOne": "one",
            |     "flatTwo": "one"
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
public class NamespacedRootBatchingDefaultsOffTestSnapshot : TestSnapshot() {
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
public class NamespacedRootBatchingNamespaceOnlyTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { issue }
     *   second: service { issue }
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
                |   second: service {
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
                |     },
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
            |       "issue": "unsharded"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     }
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
public class NamespacedRootBatchingChildShardKeysTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   one: service { value: issue(cloudId: "one") }
     *   oneAgain: service { value: issue(cloudId: "one") }
     *   two: service { value: issue(cloudId: "two") }
     *   free: service { value: issue }
     *   freeAgain: service { value: issue }
     *   mixed: service { bound: issue(cloudId: "one") free: issue }
     *   different: service { one: issue(cloudId: "one") two: issue(cloudId: "two") }
     *   flatOne: service_issue(cloudId: "one")
     *   flatTwo: service_issue(cloudId: "two")
     *   flatFree: service_issue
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
                |   mixed: service {
                |     bound: issue(cloudId: ${'$'}v0)
                |     free: issue
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "mixed": {
                |       "bound": "one",
                |       "free": "unsharded"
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
                |   different: service {
                |     one: issue(cloudId: ${'$'}v0)
                |     two: issue(cloudId: ${'$'}v1)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "one",
                |   "v1": "two"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "different": {
                |       "one": "one",
                |       "two": "two"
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
                |   rename__flatTwo__issue: issue(cloudId: ${'$'}v1)
                |   two: service {
                |     value: issue(cloudId: ${'$'}v0)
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
                |     "two": {
                |       "value": "two"
                |     },
                |     "rename__flatTwo__issue": "two"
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
                |   rename__flatOne__issue: issue(cloudId: ${'$'}v2)
                |   one: service {
                |     value: issue(cloudId: ${'$'}v0)
                |   }
                |   oneAgain: service {
                |     value: issue(cloudId: ${'$'}v1)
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
                |     "one": {
                |       "value": "one"
                |     },
                |     "oneAgain": {
                |       "value": "one"
                |     },
                |     "rename__flatOne__issue": "one"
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
                |     value: issue
                |   }
                |   freeAgain: service {
                |     value: issue
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "free": {
                |       "value": "unsharded"
                |     },
                |     "freeAgain": {
                |       "value": "unsharded"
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
     *     "mixed": {
     *       "bound": "one",
     *       "free": "unsharded"
     *     },
     *     "different": {
     *       "one": "one",
     *       "two": "two"
     *     },
     *     "one": {
     *       "value": "one"
     *     },
     *     "oneAgain": {
     *       "value": "one"
     *     },
     *     "flatOne": "one",
     *     "two": {
     *       "value": "two"
     *     },
     *     "flatTwo": "two",
     *     "free": {
     *       "value": "unsharded"
     *     },
     *     "freeAgain": {
     *       "value": "unsharded"
     *     },
     *     "flatFree": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "mixed": {
            |       "bound": "one",
            |       "free": "unsharded"
            |     },
            |     "different": {
            |       "one": "one",
            |       "two": "two"
            |     },
            |     "one": {
            |       "value": "one"
            |     },
            |     "oneAgain": {
            |       "value": "one"
            |     },
            |     "flatOne": "one",
            |     "two": {
            |       "value": "two"
            |     },
            |     "flatTwo": "two",
            |     "free": {
            |       "value": "unsharded"
            |     },
            |     "freeAgain": {
            |       "value": "unsharded"
            |     },
            |     "flatFree": "unsharded"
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
public class NamespacedRootBatchingAliasesFragmentsAndSkipsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { ...IssueFields }
     *   second: service {
     *     same: issue(cloudId: "one") @include(if: true)
     *     skipped: issue(cloudId: "two") @skip(if: true)
     *     excluded: issue(cloudId: "two") @include(if: false)
     *   }
     *   empty: service { issue @skip(if: true) }
     *   same: service_issue(cloudId: "one")
     *   skippedRoot: service_issue(cloudId: "two") @skip(if: true)
     * }
     * fragment IssueFields on ServiceQuery {
     *   same: issue(cloudId: "one")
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
                service = "__introspection",
                query = """
                | {
                |   empty: service {
                |     __nadel_placeholder: __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "empty": {
                |       "__nadel_placeholder": "ServiceQuery"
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
                |   rename__same__issue: issue(cloudId: ${'$'}v2)
                |   first: service {
                |     same: issue(cloudId: ${'$'}v0)
                |   }
                |   second: service {
                |     same: issue(cloudId: ${'$'}v1)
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
                |       "same": "one"
                |     },
                |     "second": {
                |       "same": "one"
                |     },
                |     "rename__same__issue": "one"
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
     *     "empty": {},
     *     "first": {
     *       "same": "one"
     *     },
     *     "second": {
     *       "same": "one"
     *     },
     *     "same": "one"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "empty": {},
            |     "first": {
            |       "same": "one"
            |     },
            |     "second": {
            |       "same": "one"
            |     },
            |     "same": "one"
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
public class NamespacedRootBatchingPartialErrorsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: service { same: issue(cloudId: "one", fail: true) }
     *   second: service { same: issue(cloudId: "one") }
     *   same: service_issue(cloudId: "one")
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
                |   rename__same__issue: issue(cloudId: ${'$'}v3)
                |   first: service {
                |     same: issue(cloudId: ${'$'}v0, fail: ${'$'}v1)
                |   }
                |   second: service {
                |     same: issue(cloudId: ${'$'}v2)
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
                |         "same"
                |       ],
                |       "extensions": {
                |         "classification": "DataFetchingException"
                |       }
                |     }
                |   ],
                |   "data": {
                |     "first": {
                |       "same": null
                |     },
                |     "second": {
                |       "same": "one"
                |     },
                |     "rename__same__issue": "one"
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
     *         "same"
     *       ],
     *       "extensions": {
     *         "classification": "DataFetchingException"
     *       }
     *     }
     *   ],
     *   "data": {
     *     "first": {
     *       "same": null
     *     },
     *     "second": {
     *       "same": "one"
     *     },
     *     "same": "one"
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
            |         "same"
            |       ],
            |       "extensions": {
            |         "classification": "DataFetchingException"
            |       }
            |     }
            |   ],
            |   "data": {
            |     "first": {
            |       "same": null
            |     },
            |     "second": {
            |       "same": "one"
            |     },
            |     "same": "one"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
