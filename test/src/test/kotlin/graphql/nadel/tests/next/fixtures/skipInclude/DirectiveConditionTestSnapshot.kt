// @formatter:off
package graphql.nadel.tests.next.fixtures.skipInclude

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<NullIncludeConditionWithTrueDefaultTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullIncludeConditionWithTrueDefaultTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean = true) {
     *   always: echo
     *   conditional: echo @include(if: $condition)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "condition": null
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
     *       "message": "Variable '$condition' supplied null for non-null directive argument 'if' of
     * type 'Boolean!'.",
     *       "extensions": {
     *         "classification": "NadelNullDirectiveArgumentError"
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
            |       "message": "Variable '${'$'}condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
            |       "extensions": {
            |         "classification": "NadelNullDirectiveArgumentError"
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullIncludeConditionWithFalseDefaultTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean = false) {
     *   always: echo
     *   conditional: echo @include(if: $condition)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "condition": null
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
     *       "message": "Variable '$condition' supplied null for non-null directive argument 'if' of
     * type 'Boolean!'.",
     *       "extensions": {
     *         "classification": "NadelNullDirectiveArgumentError"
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
            |       "message": "Variable '${'$'}condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
            |       "extensions": {
            |         "classification": "NadelNullDirectiveArgumentError"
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullSkipConditionWithTrueDefaultTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean = true) {
     *   always: echo
     *   conditional: echo @skip(if: $condition)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "condition": null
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
     *       "message": "Variable '$condition' supplied null for non-null directive argument 'if' of
     * type 'Boolean!'.",
     *       "extensions": {
     *         "classification": "NadelNullDirectiveArgumentError"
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
            |       "message": "Variable '${'$'}condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
            |       "extensions": {
            |         "classification": "NadelNullDirectiveArgumentError"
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class NullSkipConditionWithFalseDefaultTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean = false) {
     *   always: echo
     *   conditional: echo @skip(if: $condition)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "condition": null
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
     *       "message": "Variable '$condition' supplied null for non-null directive argument 'if' of
     * type 'Boolean!'.",
     *       "extensions": {
     *         "classification": "NadelNullDirectiveArgumentError"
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
            |       "message": "Variable '${'$'}condition' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
            |       "extensions": {
            |         "classification": "NadelNullDirectiveArgumentError"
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class MissingRequiredIncludeConditionTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean!) {
     *   echo @include(if: $condition)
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
     *       "message": "Variable 'condition' has an invalid value: Variable 'condition' has coerced
     * Null value for NonNull type 'Boolean!'",
     *       "locations": [
     *         {
     *           "line": 1,
     *           "column": 7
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
            |       "message": "Variable 'condition' has an invalid value: Variable 'condition' has coerced Null value for NonNull type 'Boolean!'",
            |       "locations": [
            |         {
            |           "line": 1,
            |           "column": 7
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class MissingRequiredSkipConditionTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query($condition: Boolean!) {
     *   echo @skip(if: $condition)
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
     *       "message": "Variable 'condition' has an invalid value: Variable 'condition' has coerced
     * Null value for NonNull type 'Boolean!'",
     *       "locations": [
     *         {
     *           "line": 1,
     *           "column": 7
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
            |       "message": "Variable 'condition' has an invalid value: Variable 'condition' has coerced Null value for NonNull type 'Boolean!'",
            |       "locations": [
            |         {
            |           "line": 1,
            |           "column": 7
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class DirectiveConditionDefaultsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query(
     *   $defaultTrue: Boolean = true
     *   $defaultFalse: Boolean = false
     *   $suppliedTrue: Boolean = false
     *   $suppliedFalse: Boolean = true
     * ) {
     *   always: echo
     *   includeDefaultTrue: echo @include(if: $defaultTrue)
     *   includeDefaultFalse: echo @include(if: $defaultFalse)
     *   skipDefaultTrue: echo @skip(if: $defaultTrue)
     *   skipDefaultFalse: echo @skip(if: $defaultFalse)
     *   includeSuppliedTrue: echo @include(if: $suppliedTrue)
     *   includeSuppliedFalse: echo @include(if: $suppliedFalse)
     *   skipSuppliedTrue: echo @skip(if: $suppliedTrue)
     *   skipSuppliedFalse: echo @skip(if: $suppliedFalse)
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "suppliedTrue": true,
     *   "suppliedFalse": false
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   always: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "always": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   includeDefaultTrue: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "includeDefaultTrue": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   includeSuppliedTrue: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "includeSuppliedTrue": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   skipDefaultFalse: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "skipDefaultFalse": "value"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | {
                |   skipSuppliedFalse: echo
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "skipSuppliedFalse": "value"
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
     *     "always": "value",
     *     "includeDefaultTrue": "value",
     *     "skipDefaultFalse": "value",
     *     "includeSuppliedTrue": "value",
     *     "skipSuppliedFalse": "value"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "always": "value",
            |     "includeDefaultTrue": "value",
            |     "skipDefaultFalse": "value",
            |     "includeSuppliedTrue": "value",
            |     "skipSuppliedFalse": "value"
            |   }
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
            ),
        )
}
