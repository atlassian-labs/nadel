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
    graphql.nadel.tests.next.update<HiddenFieldIntrospectionTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class HiddenFieldIntrospectionTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query {
     *   __schema {
     *     types {
     *       name
     *       fields {
     *         name
     *       }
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
                | {
                |   __schema {
                |     types {
                |       fields {
                |         name
                |       }
                |       name
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "__schema": {
                |       "types": [
                |         {
                |           "name": "Boolean",
                |           "fields": null
                |         },
                |         {
                |           "name": "Float",
                |           "fields": null
                |         },
                |         {
                |           "name": "ID",
                |           "fields": null
                |         },
                |         {
                |           "name": "Int",
                |           "fields": null
                |         },
                |         {
                |           "name": "Issue",
                |           "fields": [
                |             {
                |               "name": "id"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "JSON",
                |           "fields": null
                |         },
                |         {
                |           "name": "NadelBatchObjectIdentifiedBy",
                |           "fields": null
                |         },
                |         {
                |           "name": "NadelHydrationArgument",
                |           "fields": null
                |         },
                |         {
                |           "name": "NadelHydrationCondition",
                |           "fields": null
                |         },
                |         {
                |           "name": "NadelHydrationResultCondition",
                |           "fields": null
                |         },
                |         {
                |           "name": "NadelHydrationResultFieldPredicate",
                |           "fields": null
                |         },
                |         {
                |           "name": "Query",
                |           "fields": [
                |             {
                |               "name": "issueById"
                |             },
                |             {
                |               "name": "echo"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "String",
                |           "fields": null
                |         },
                |         {
                |           "name": "__Directive",
                |           "fields": [
                |             {
                |               "name": "name"
                |             },
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "isRepeatable"
                |             },
                |             {
                |               "name": "locations"
                |             },
                |             {
                |               "name": "args"
                |             },
                |             {
                |               "name": "isDeprecated"
                |             },
                |             {
                |               "name": "deprecationReason"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__DirectiveLocation",
                |           "fields": null
                |         },
                |         {
                |           "name": "__EnumValue",
                |           "fields": [
                |             {
                |               "name": "name"
                |             },
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "isDeprecated"
                |             },
                |             {
                |               "name": "deprecationReason"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__Field",
                |           "fields": [
                |             {
                |               "name": "name"
                |             },
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "args"
                |             },
                |             {
                |               "name": "type"
                |             },
                |             {
                |               "name": "isDeprecated"
                |             },
                |             {
                |               "name": "deprecationReason"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__InputValue",
                |           "fields": [
                |             {
                |               "name": "name"
                |             },
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "type"
                |             },
                |             {
                |               "name": "defaultValue"
                |             },
                |             {
                |               "name": "isDeprecated"
                |             },
                |             {
                |               "name": "deprecationReason"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__Schema",
                |           "fields": [
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "types"
                |             },
                |             {
                |               "name": "queryType"
                |             },
                |             {
                |               "name": "mutationType"
                |             },
                |             {
                |               "name": "directives"
                |             },
                |             {
                |               "name": "subscriptionType"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__Type",
                |           "fields": [
                |             {
                |               "name": "kind"
                |             },
                |             {
                |               "name": "name"
                |             },
                |             {
                |               "name": "description"
                |             },
                |             {
                |               "name": "fields"
                |             },
                |             {
                |               "name": "interfaces"
                |             },
                |             {
                |               "name": "possibleTypes"
                |             },
                |             {
                |               "name": "enumValues"
                |             },
                |             {
                |               "name": "inputFields"
                |             },
                |             {
                |               "name": "ofType"
                |             },
                |             {
                |               "name": "isOneOf"
                |             },
                |             {
                |               "name": "specifiedByURL"
                |             }
                |           ]
                |         },
                |         {
                |           "name": "__TypeKind",
                |           "fields": null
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
     *       "types": [
     *         {
     *           "name": "Boolean",
     *           "fields": null
     *         },
     *         {
     *           "name": "Float",
     *           "fields": null
     *         },
     *         {
     *           "name": "ID",
     *           "fields": null
     *         },
     *         {
     *           "name": "Int",
     *           "fields": null
     *         },
     *         {
     *           "name": "Issue",
     *           "fields": [
     *             {
     *               "name": "id"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "JSON",
     *           "fields": null
     *         },
     *         {
     *           "name": "NadelBatchObjectIdentifiedBy",
     *           "fields": null
     *         },
     *         {
     *           "name": "NadelHydrationArgument",
     *           "fields": null
     *         },
     *         {
     *           "name": "NadelHydrationCondition",
     *           "fields": null
     *         },
     *         {
     *           "name": "NadelHydrationResultCondition",
     *           "fields": null
     *         },
     *         {
     *           "name": "NadelHydrationResultFieldPredicate",
     *           "fields": null
     *         },
     *         {
     *           "name": "Query",
     *           "fields": [
     *             {
     *               "name": "issueById"
     *             },
     *             {
     *               "name": "echo"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "String",
     *           "fields": null
     *         },
     *         {
     *           "name": "__Directive",
     *           "fields": [
     *             {
     *               "name": "name"
     *             },
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "isRepeatable"
     *             },
     *             {
     *               "name": "locations"
     *             },
     *             {
     *               "name": "args"
     *             },
     *             {
     *               "name": "isDeprecated"
     *             },
     *             {
     *               "name": "deprecationReason"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__DirectiveLocation",
     *           "fields": null
     *         },
     *         {
     *           "name": "__EnumValue",
     *           "fields": [
     *             {
     *               "name": "name"
     *             },
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "isDeprecated"
     *             },
     *             {
     *               "name": "deprecationReason"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__Field",
     *           "fields": [
     *             {
     *               "name": "name"
     *             },
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "args"
     *             },
     *             {
     *               "name": "type"
     *             },
     *             {
     *               "name": "isDeprecated"
     *             },
     *             {
     *               "name": "deprecationReason"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__InputValue",
     *           "fields": [
     *             {
     *               "name": "name"
     *             },
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "type"
     *             },
     *             {
     *               "name": "defaultValue"
     *             },
     *             {
     *               "name": "isDeprecated"
     *             },
     *             {
     *               "name": "deprecationReason"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__Schema",
     *           "fields": [
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "types"
     *             },
     *             {
     *               "name": "queryType"
     *             },
     *             {
     *               "name": "mutationType"
     *             },
     *             {
     *               "name": "directives"
     *             },
     *             {
     *               "name": "subscriptionType"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__Type",
     *           "fields": [
     *             {
     *               "name": "kind"
     *             },
     *             {
     *               "name": "name"
     *             },
     *             {
     *               "name": "description"
     *             },
     *             {
     *               "name": "fields"
     *             },
     *             {
     *               "name": "interfaces"
     *             },
     *             {
     *               "name": "possibleTypes"
     *             },
     *             {
     *               "name": "enumValues"
     *             },
     *             {
     *               "name": "inputFields"
     *             },
     *             {
     *               "name": "ofType"
     *             },
     *             {
     *               "name": "isOneOf"
     *             },
     *             {
     *               "name": "specifiedByURL"
     *             }
     *           ]
     *         },
     *         {
     *           "name": "__TypeKind",
     *           "fields": null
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
            |       "types": [
            |         {
            |           "name": "Boolean",
            |           "fields": null
            |         },
            |         {
            |           "name": "Float",
            |           "fields": null
            |         },
            |         {
            |           "name": "ID",
            |           "fields": null
            |         },
            |         {
            |           "name": "Int",
            |           "fields": null
            |         },
            |         {
            |           "name": "Issue",
            |           "fields": [
            |             {
            |               "name": "id"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "JSON",
            |           "fields": null
            |         },
            |         {
            |           "name": "NadelBatchObjectIdentifiedBy",
            |           "fields": null
            |         },
            |         {
            |           "name": "NadelHydrationArgument",
            |           "fields": null
            |         },
            |         {
            |           "name": "NadelHydrationCondition",
            |           "fields": null
            |         },
            |         {
            |           "name": "NadelHydrationResultCondition",
            |           "fields": null
            |         },
            |         {
            |           "name": "NadelHydrationResultFieldPredicate",
            |           "fields": null
            |         },
            |         {
            |           "name": "Query",
            |           "fields": [
            |             {
            |               "name": "issueById"
            |             },
            |             {
            |               "name": "echo"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "String",
            |           "fields": null
            |         },
            |         {
            |           "name": "__Directive",
            |           "fields": [
            |             {
            |               "name": "name"
            |             },
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "isRepeatable"
            |             },
            |             {
            |               "name": "locations"
            |             },
            |             {
            |               "name": "args"
            |             },
            |             {
            |               "name": "isDeprecated"
            |             },
            |             {
            |               "name": "deprecationReason"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__DirectiveLocation",
            |           "fields": null
            |         },
            |         {
            |           "name": "__EnumValue",
            |           "fields": [
            |             {
            |               "name": "name"
            |             },
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "isDeprecated"
            |             },
            |             {
            |               "name": "deprecationReason"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__Field",
            |           "fields": [
            |             {
            |               "name": "name"
            |             },
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "args"
            |             },
            |             {
            |               "name": "type"
            |             },
            |             {
            |               "name": "isDeprecated"
            |             },
            |             {
            |               "name": "deprecationReason"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__InputValue",
            |           "fields": [
            |             {
            |               "name": "name"
            |             },
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "type"
            |             },
            |             {
            |               "name": "defaultValue"
            |             },
            |             {
            |               "name": "isDeprecated"
            |             },
            |             {
            |               "name": "deprecationReason"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__Schema",
            |           "fields": [
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "types"
            |             },
            |             {
            |               "name": "queryType"
            |             },
            |             {
            |               "name": "mutationType"
            |             },
            |             {
            |               "name": "directives"
            |             },
            |             {
            |               "name": "subscriptionType"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__Type",
            |           "fields": [
            |             {
            |               "name": "kind"
            |             },
            |             {
            |               "name": "name"
            |             },
            |             {
            |               "name": "description"
            |             },
            |             {
            |               "name": "fields"
            |             },
            |             {
            |               "name": "interfaces"
            |             },
            |             {
            |               "name": "possibleTypes"
            |             },
            |             {
            |               "name": "enumValues"
            |             },
            |             {
            |               "name": "inputFields"
            |             },
            |             {
            |               "name": "ofType"
            |             },
            |             {
            |               "name": "isOneOf"
            |             },
            |             {
            |               "name": "specifiedByURL"
            |             }
            |           ]
            |         },
            |         {
            |           "name": "__TypeKind",
            |           "fields": null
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
