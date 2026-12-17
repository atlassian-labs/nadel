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
    graphql.nadel.tests.next.update<InputObjectFieldDefaultsTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class InputObjectFieldDefaultsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query Defaults(
     *   $input: ExampleInput!
     *   $defaultInput: ExampleInput! = { required: "variable default" }
     *   $missingLabel: String
     *   $missingLimit: Int
     *   $nullLabel: String
     * ) {
     *   literal: echo(input: { required: "literal" })
     *   variable: echo(input: $input)
     *   variableDefault: echo(input: $defaultInput)
     *   missingVariables: echo(
     *     input: {
     *       required: "missing variables"
     *       label: $missingLabel
     *       limit: $missingLimit
     *     }
     *   )
     *   explicitNulls: echo(
     *     input: {
     *         required: "nulls"
     *         label: $nullLabel
     *         nested: null
     *         items: null
     *     }
     *   )
     *   overrides: echo(
     *     input: {
     *       required: "overrides"
     *       limit: 0
     *       label: "custom"
     *       nested: { enabled: false }
     *       items: [{ enabled: false }]
     *     }
     *   )
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {
     *   "input": {
     *     "required": "variable",
     *     "nested": {},
     *     "items": [
     *       {}
     *     ]
     *   },
     *   "nullLabel": null
     * }
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   explicitNulls: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "nulls",
                |     "label": null,
                |     "nested": null,
                |     "items": null
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "explicitNulls": "{\"required\":\"nulls\",\"limit\":20,\"label\":null,\"nested\":null,\"items\":null}"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   literal: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "literal"
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "literal": "{\"required\":\"literal\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   missingVariables: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "missing variables"
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "missingVariables": "{\"required\":\"missing variables\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   overrides: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "overrides",
                |     "limit": 0,
                |     "label": "custom",
                |     "nested": {
                |       "enabled": false
                |     },
                |     "items": [
                |       {
                |         "enabled": false
                |       }
                |     ]
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "overrides": "{\"required\":\"overrides\",\"limit\":0,\"label\":\"custom\",\"nested\":{\"enabled\":false,\"tag\":null},\"items\":[{\"enabled\":false,\"tag\":null}]}"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   variable: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "variable",
                |     "nested": {},
                |     "items": [
                |       {}
                |     ]
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "variable": "{\"required\":\"variable\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}"
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "echo",
                query = """
                | query Defaults(${'$'}v0: ExampleInput!) {
                |   variableDefault: echo(input: ${'$'}v0)
                | }
                """.trimMargin(),
                variables = """
                | {
                |   "v0": {
                |     "required": "variable default"
                |   }
                | }
                """.trimMargin(),
                result = """
                | {
                |   "data": {
                |     "variableDefault": "{\"required\":\"variable default\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}"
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
     *     "literal":
     * "{\"required\":\"literal\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
     *     "variable":
     * "{\"required\":\"variable\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
     *     "variableDefault": "{\"required\":\"variable
     * default\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
     *     "missingVariables": "{\"required\":\"missing
     * variables\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
     *     "explicitNulls":
     * "{\"required\":\"nulls\",\"limit\":20,\"label\":null,\"nested\":null,\"items\":null}",
     *     "overrides":
     * "{\"required\":\"overrides\",\"limit\":0,\"label\":\"custom\",\"nested\":{\"enabled\":false,\"tag\":null},\"items\":[{\"enabled\":false,\"tag\":null}]}"
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "literal": "{\"required\":\"literal\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
            |     "variable": "{\"required\":\"variable\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
            |     "variableDefault": "{\"required\":\"variable default\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
            |     "missingVariables": "{\"required\":\"missing variables\",\"limit\":20,\"label\":\"default\",\"nested\":{\"enabled\":true,\"tag\":null},\"items\":[{\"enabled\":true,\"tag\":null}]}",
            |     "explicitNulls": "{\"required\":\"nulls\",\"limit\":20,\"label\":null,\"nested\":null,\"items\":null}",
            |     "overrides": "{\"required\":\"overrides\",\"limit\":0,\"label\":\"custom\",\"nested\":{\"enabled\":false,\"tag\":null},\"items\":[{\"enabled\":false,\"tag\":null}]}"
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
public class MissingRequiredInputObjectFieldTestSnapshot : TestSnapshot() {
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
     *   "input": {}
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

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class UnknownInputObjectFieldTestSnapshot : TestSnapshot() {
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
     *     "unknown": "value"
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
     * input object type 'ExampleInput' ",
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
            |       "message": "The variables input contains a field name 'unknown' that is not defined for input object type 'ExampleInput' ",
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
public class UnknownNestedInputObjectFieldTestSnapshot : TestSnapshot() {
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
     *     "nested": {
     *       "unknown": true
     *     }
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
