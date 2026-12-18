// @formatter:off
package graphql.nadel.tests.next.fixtures.introspection

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<GoodFaithIntrospectionRejectedTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class GoodFaithIntrospectionRejectedTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: __type(name: "Echo") {
     *     name
     *   }
     *   second: __type(name: "Echo") {
     *     name
     *   }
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
            )

    /**
     * ```json
     * {
     *   "errors": [
     *     {
     *       "message": "This request is not asking for introspection in good faith - Query.__type
     * is present too often!",
     *       "extensions": {
     *         "classification": "BadFaithIntrospection"
     *       }
     *     }
     *   ]
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "errors": [
            |     {
            |       "message": "This request is not asking for introspection in good faith - Query.__type is present too often!",
            |       "extensions": {
            |         "classification": "BadFaithIntrospection"
            |       }
            |     }
            |   ]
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
public class GoodFaithIntrospectionDisabledTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: __type(name: "Echo") {
     *     name
     *   }
     *   second: __type(name: "Echo") {
     *     name
     *   }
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
                | query (${'$'}v0: String!) {
                |   first: __type(name: ${'$'}v0) {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "Echo"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "first": {
                |       "name": "Echo"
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
                | query (${'$'}v0: String!) {
                |   second: __type(name: ${'$'}v0) {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "Echo"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "second": {
                |       "name": "Echo"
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
     *       "name": "Echo"
     *     },
     *     "second": {
     *       "name": "Echo"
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
            |       "name": "Echo"
            |     },
            |     "second": {
            |       "name": "Echo"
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
public class GoodFaithIntrospectionDisabledWithQueryLimitsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * {
     *   first: __type(name: "Echo") {
     *     name
     *   }
     *   second: __type(name: "Echo") {
     *     name
     *   }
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
            )

    /**
     * ```json
     * {
     *   "errors": [
     *     {
     *       "message": "Query has 2 fields which exceeds maximum allowed 1",
     *       "locations": [],
     *       "extensions": {
     *         "classification": "ValidationError"
     *       }
     *     }
     *   ]
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "errors": [
            |     {
            |       "message": "Query has 2 fields which exceeds maximum allowed 1",
            |       "locations": [],
            |       "extensions": {
            |         "classification": "ValidationError"
            |       }
            |     }
            |   ]
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
