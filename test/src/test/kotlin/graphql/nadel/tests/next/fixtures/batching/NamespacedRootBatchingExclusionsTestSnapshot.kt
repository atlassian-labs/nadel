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
    graphql.nadel.tests.next.update<NamespacedRootBatchingPartitionedNamespaceTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NamespacedRootBatchingPartitionedNamespaceTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   split: service { partitioned(ids: ["one:A", "two:B"]) }
     *   first: service { issue }
     *   second: service { issue }
     *   flat: service_issue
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
                | query (${'$'}v0: [ID!]!) {
                |   split: service {
                |     partitioned(ids: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "split": {
                |       "partitioned": [
                |         "one:A"
                |       ]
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
                | query (${'$'}v0: [ID!]!) {
                |   split: service {
                |     partitioned(ids: ${'$'}v0)
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "split": {
                |       "partitioned": [
                |         "two:B"
                |       ]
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
                |   rename__flat__issue: issue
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
                |     },
                |     "rename__flat__issue": "unsharded"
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
     *     "split": {
     *       "partitioned": [
     *         "one:A",
     *         "two:B"
     *       ]
     *     },
     *     "first": {
     *       "issue": "unsharded"
     *     },
     *     "second": {
     *       "issue": "unsharded"
     *     },
     *     "flat": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "split": {
            |       "partitioned": [
            |         "one:A",
            |         "two:B"
            |       ]
            |     },
            |     "first": {
            |       "issue": "unsharded"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     },
            |     "flat": "unsharded"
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
public class NamespacedRootBatchingPartitionedRootsNamespacesOffTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   partitioned(ids: ["one:A", "two:B"])
     *   flat: service_issue
     *   first: service { issue }
     *   second: service { issue }
     *   reversed: partitioned(ids: ["two:B", "one:A"])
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
                | query (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "one:A"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "two:B"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   reversed: partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "reversed": [
                |       "one:A"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   reversed: partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "reversed": [
                |       "two:B"
                |     ]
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
                |   rename__flat__issue: issue
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "rename__flat__issue": "unsharded"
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
     *     "partitioned": [
     *       "one:A",
     *       "two:B"
     *     ],
     *     "first": {
     *       "issue": "unsharded"
     *     },
     *     "second": {
     *       "issue": "unsharded"
     *     },
     *     "reversed": [
     *       "two:B",
     *       "one:A"
     *     ],
     *     "flat": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "partitioned": [
            |       "one:A",
            |       "two:B"
            |     ],
            |     "first": {
            |       "issue": "unsharded"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     },
            |     "reversed": [
            |       "two:B",
            |       "one:A"
            |     ],
            |     "flat": "unsharded"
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
public class NamespacedRootBatchingPartitionedRootsNamespacesOnTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   partitioned(ids: ["one:A", "two:B"])
     *   flat: service_issue
     *   first: service { issue }
     *   second: service { issue }
     *   reversed: partitioned(ids: ["two:B", "one:A"])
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
                | query (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "one:A"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "two:B"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   reversed: partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "reversed": [
                |       "one:A"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | query (${'$'}v0: [ID!]!) {
                |   reversed: partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "reversed": [
                |       "two:B"
                |     ]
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
                |   rename__flat__issue: issue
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
                |     "rename__flat__issue": "unsharded",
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
     *     "partitioned": [
     *       "one:A",
     *       "two:B"
     *     ],
     *     "reversed": [
     *       "two:B",
     *       "one:A"
     *     ],
     *     "first": {
     *       "issue": "unsharded"
     *     },
     *     "second": {
     *       "issue": "unsharded"
     *     },
     *     "flat": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "partitioned": [
            |       "one:A",
            |       "two:B"
            |     ],
            |     "reversed": [
            |       "two:B",
            |       "one:A"
            |     ],
            |     "first": {
            |       "issue": "unsharded"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     },
            |     "flat": "unsharded"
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
public class NamespacedRootBatchingPartitionedMutationNamespacesOffTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * mutation {
     *   partitioned(ids: ["one:A", "two:B"])
     *   update(value: "three")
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
                | mutation (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "two:B"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | mutation (${'$'}v0: [ID!]!, ${'$'}v1: String!) {
                |   partitioned(ids: ${'$'}v0)
                |   update(value: ${'$'}v1)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ],
                |   "v1": "three"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "one:A"
                |     ],
                |     "update": "three"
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
     *     "partitioned": [
     *       "one:A",
     *       "two:B"
     *     ],
     *     "update": "three"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "partitioned": [
            |       "one:A",
            |       "two:B"
            |     ],
            |     "update": "three"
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
public class NamespacedRootBatchingPartitionedMutationNamespacesOnTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * mutation {
     *   partitioned(ids: ["one:A", "two:B"])
     *   update(value: "three")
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
                | mutation (${'$'}v0: [ID!]!) {
                |   partitioned(ids: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "two:B"
                |   ]
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "two:B"
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "issues",
                query = """
                | mutation (${'$'}v0: [ID!]!, ${'$'}v1: String!) {
                |   partitioned(ids: ${'$'}v0)
                |   update(value: ${'$'}v1)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": [
                |     "one:A"
                |   ],
                |   "v1": "three"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "partitioned": [
                |       "one:A"
                |     ],
                |     "update": "three"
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
     *     "partitioned": [
     *       "one:A",
     *       "two:B"
     *     ],
     *     "update": "three"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "partitioned": [
            |       "one:A",
            |       "two:B"
            |     ],
            |     "update": "three"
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
public class NamespacedRootBatchingMutationNamespacesOffTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * mutation {
     *   first: service { update(value: "one") }
     *   second: service { update(value: "two") }
     *   flatOne: service_update(value: "three")
     *   flatTwo: service_update(value: "four")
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
                | mutation (${'$'}v0: String!) {
                |   first: service {
                |     update(value: ${'$'}v0)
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
                |       "update": "one"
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
                | mutation (${'$'}v0: String!) {
                |   second: service {
                |     update(value: ${'$'}v0)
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
                |       "update": "two"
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
                | mutation (${'$'}v0: String!, ${'$'}v1: String!) {
                |   rename__flatOne__update: update(value: ${'$'}v0)
                |   rename__flatTwo__update: update(value: ${'$'}v1)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "three",
                |   "v1": "four"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__update": "three",
                |     "rename__flatTwo__update": "four"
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
     *       "update": "one"
     *     },
     *     "second": {
     *       "update": "two"
     *     },
     *     "flatOne": "three",
     *     "flatTwo": "four"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "update": "one"
            |     },
            |     "second": {
            |       "update": "two"
            |     },
            |     "flatOne": "three",
            |     "flatTwo": "four"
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
public class NamespacedRootBatchingMutationNamespacesOnTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * mutation {
     *   first: service { update(value: "one") }
     *   second: service { update(value: "two") }
     *   flatOne: service_update(value: "three")
     *   flatTwo: service_update(value: "four")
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
                | mutation (${'$'}v0: String!) {
                |   first: service {
                |     update(value: ${'$'}v0)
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
                |       "update": "one"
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
                | mutation (${'$'}v0: String!) {
                |   second: service {
                |     update(value: ${'$'}v0)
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
                |       "update": "two"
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
                | mutation (${'$'}v0: String!, ${'$'}v1: String!) {
                |   rename__flatOne__update: update(value: ${'$'}v0)
                |   rename__flatTwo__update: update(value: ${'$'}v1)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "three",
                |   "v1": "four"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "rename__flatOne__update": "three",
                |     "rename__flatTwo__update": "four"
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
     *       "update": "one"
     *     },
     *     "second": {
     *       "update": "two"
     *     },
     *     "flatOne": "three",
     *     "flatTwo": "four"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "first": {
            |       "update": "one"
            |     },
            |     "second": {
            |       "update": "two"
            |     },
            |     "flatOne": "three",
            |     "flatTwo": "four"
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
public class NamespacedRootBatchingIntrospectionTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   rootType: __typename
     *   first: service { namespaceType: __typename issue }
     *   second: service { issue }
     *   typeOnly: service { name: __typename }
     *   flat: service_issue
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
                |   first: service {
                |     namespaceType: __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "namespaceType": "ServiceQuery"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "__introspection",
                query = """
                | {
                |   rootType: __typename
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "rootType": "Query"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "__introspection",
                query = """
                | {
                |   typeOnly: service {
                |     name: __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "typeOnly": {
                |       "name": "ServiceQuery"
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
                |   rename__flat__issue: issue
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
                |     },
                |     "rename__flat__issue": "unsharded"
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
     *     "rootType": "Query",
     *     "first": {
     *       "namespaceType": "ServiceQuery",
     *       "issue": "unsharded"
     *     },
     *     "typeOnly": {
     *       "name": "ServiceQuery"
     *     },
     *     "second": {
     *       "issue": "unsharded"
     *     },
     *     "flat": "unsharded"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "rootType": "Query",
            |     "first": {
            |       "namespaceType": "ServiceQuery",
            |       "issue": "unsharded"
            |     },
            |     "typeOnly": {
            |       "name": "ServiceQuery"
            |     },
            |     "second": {
            |       "issue": "unsharded"
            |     },
            |     "flat": "unsharded"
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
public class NamespacedRootBatchingDynamicServiceResolutionTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   dynamic: service { node(id: "child") { id } }
     *   first: service { plain }
     *   second: service { plain }
     *   top: node(id: "root") { id }
     *   plain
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
                | query (${'$'}v0: ID!) {
                |   dynamic: service {
                |     node(id: ${'$'}v0) {
                |       id
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "child"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "dynamic": {
                |       "node": {
                |         "id": "child"
                |       }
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
                | query (${'$'}v0: ID!) {
                |   top: node(id: ${'$'}v0) {
                |     id
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "root"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "top": {
                |       "id": "root"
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
                |   plain
                |   first: service {
                |     plain
                |   }
                |   second: service {
                |     plain
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "plain": "ok"
                |     },
                |     "second": {
                |       "plain": "ok"
                |     },
                |     "plain": "ok"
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
     *     "dynamic": {
     *       "node": {
     *         "id": "child"
     *       }
     *     },
     *     "top": {
     *       "id": "root"
     *     },
     *     "first": {
     *       "plain": "ok"
     *     },
     *     "second": {
     *       "plain": "ok"
     *     },
     *     "plain": "ok"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "dynamic": {
            |       "node": {
            |         "id": "child"
            |       }
            |     },
            |     "top": {
            |       "id": "root"
            |     },
            |     "first": {
            |       "plain": "ok"
            |     },
            |     "second": {
            |       "plain": "ok"
            |     },
            |     "plain": "ok"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
