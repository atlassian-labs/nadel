package graphql.nadel.tests.next.fixtures.basic

import graphql.nadel.engine.util.JsonMap
import graphql.nadel.tests.jsonObjectMapper
import graphql.nadel.tests.next.NadelIntegrationTest
import org.intellij.lang.annotations.Language

class InputObjectFieldDefaultsTest : InputObjectCoercionTest(
    query = """
        query Defaults(
          ${'$'}input: ExampleInput!
          ${'$'}defaultInput: ExampleInput! = { required: "variable default" }
          ${'$'}missingLabel: String
          ${'$'}missingLimit: Int
          ${'$'}nullLabel: String
        ) {
          literal: echo(input: { required: "literal" })
          variable: echo(input: ${'$'}input)
          variableDefault: echo(input: ${'$'}defaultInput)
          missingVariables: echo(
            input: {
              required: "missing variables"
              label: ${'$'}missingLabel
              limit: ${'$'}missingLimit
            }
          )
          explicitNulls: echo(
            input: {
                required: "nulls"
                label: ${'$'}nullLabel
                nested: null
                items: null
            }
          )
          overrides: echo(
            input: {
              required: "overrides"
              limit: 0
              label: "custom"
              nested: { enabled: false }
              items: [{ enabled: false }]
            }
          )
        }
    """.trimIndent(),
    variables = mapOf(
        "input" to mapOf(
            "required" to "variable",
            "nested" to emptyMap<String, Any?>(),
            "items" to listOf(emptyMap<String, Any?>()),
        ),
        "nullLabel" to null,
    ),
)

class MissingRequiredInputObjectFieldTest : InputObjectCoercionTest(
    variables = mapOf("input" to emptyMap<String, Any?>()),
)

class NullRequiredInputObjectFieldTest : InputObjectCoercionTest(
    variables = mapOf("input" to mapOf("required" to null)),
)

class UnknownInputObjectFieldTest : InputObjectCoercionTest(
    variables = mapOf("input" to mapOf("required" to "value", "unknown" to "value")),
)

class UnknownNestedInputObjectFieldTest : InputObjectCoercionTest(
    variables = mapOf("input" to mapOf("required" to "value", "nested" to mapOf("unknown" to true))),
)

class UnknownListInputObjectFieldTest : InputObjectCoercionTest(
    variables = mapOf("input" to mapOf("required" to "value", "items" to listOf(mapOf("unknown" to true)))),
)

abstract class InputObjectCoercionTest(
    @Language("GraphQL") query: String = """
        query Input(${'$'}input: ExampleInput!) {
          echo(input: ${'$'}input)
        }
    """.trimIndent(),
    variables: JsonMap,
) : NadelIntegrationTest(
    query = query,
    variables = variables,
    services = listOf(
        Service(
            name = "echo",
            overallSchema = """
                type Query {
                  echo(input: ExampleInput!): String!
                }
                input ExampleInput {
                  required: String!
                  limit: Int! = 20
                  label: String = "default"
                  nested: NestedInput = {}
                  items: [NestedInput!] = [{}]
                  optional: String
                }
                input NestedInput {
                  enabled: Boolean! = true
                  tag: String = null
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("echo") { env ->
                        jsonObjectMapper.writeValueAsString(env.getArgument<Map<String, Any?>>("input"))
                    }
                }
            },
        ),
    ),
)
