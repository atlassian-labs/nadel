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
    graphql.nadel.tests.next.update<NullRequiredInputObjectFieldTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullRequiredInputObjectFieldTestSnapshot : TestSnapshot() {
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
     *     "required": null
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
     *       "message": "Variable 'input' has an invalid value: Field 'required' has coerced Null
     * value for NonNull type 'String!'",
     *       "locations": [
     *         {
     *           "line": 1,
     *           "column": 13
     *         }
     *       ],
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
            |       "message": "Variable 'input' has an invalid value: Field 'required' has coerced Null value for NonNull type 'String!'",
            |       "locations": [
            |         {
            |           "line": 1,
            |           "column": 13
            |         }
            |       ],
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
