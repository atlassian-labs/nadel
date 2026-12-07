// @formatter:off
package graphql.nadel.tests.next.fixtures.basic

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<UnknownListInputObjectFieldTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class UnknownListInputObjectFieldTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query Input($input: ExampleInput!) {
     *   echo(input: $input)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "input": {
     *     "required": "value",
     *     "items": [
     *       {
     *         "unknown": true
     *       }
     *     ]
     *   }
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            )

    /**
     * ```json
     * {
     *   "errors": [
     *     {
     *       "message": "The variables input contains a field name 'unknown' that is not defined for
     * input object type 'NestedInput' ",
     *       "extensions": {
     *         "classification": "ValidationError"
     *       }
     *     }
     *   ],
     *   "data": null
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "errors": [
            |     {
            |       "message": "The variables input contains a field name 'unknown' that is not defined for input object type 'NestedInput' ",
            |       "extensions": {
            |         "classification": "ValidationError"
            |       }
            |     }
            |   ],
            |   "data": null
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
