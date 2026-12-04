// @formatter:off
package graphql.nadel.tests.legacy.hidden

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<`introspection does not show hidden fields`>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots
 */
@Suppress("unused")
public class `introspection does not show hidden fields snapshot` : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query introspection_query {
     *   __schema {
     *     queryType {
     *       fields(includeDeprecated: false) {
     *         name
     *       }
     *     }
     *   }
     *   __type(name: "World") {
     *     name
     *     fields {
     *       name
     *     }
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
                | query introspection_query(${'$'}v0: Boolean!) {
                |   __schema {
                |     queryType {
                |       fields(includeDeprecated: ${'$'}v0) {
                |         name
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": false
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "__schema": {
                |       "queryType": {
                |         "fields": [
                |           {
                |             "name": "hello"
                |           }
                |         ]
                |       }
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
                | query introspection_query(${'$'}v0: String!) {
                |   __type(name: ${'$'}v0) {
                |     fields {
                |       name
                |     }
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": "World"
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "__type": {
                |       "name": "World",
                |       "fields": [
                |         {
                |           "name": "id"
                |         },
                |         {
                |           "name": "name"
                |         }
                |       ]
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
     *     "__schema": {
     *       "queryType": {
     *         "fields": [
     *           {
     *             "name": "hello"
     *           }
     *         ]
     *       }
     *     },
     *     "__type": {
     *       "name": "World",
     *       "fields": [
     *         {
     *           "name": "id"
     *         },
     *         {
     *           "name": "name"
     *         }
     *       ]
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "__schema": {
            |       "queryType": {
            |         "fields": [
            |           {
            |             "name": "hello"
            |           }
            |         ]
            |       }
            |     },
            |     "__type": {
            |       "name": "World",
            |       "fields": [
            |         {
            |           "name": "id"
            |         },
            |         {
            |           "name": "name"
            |         }
            |       ]
            |     }
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
