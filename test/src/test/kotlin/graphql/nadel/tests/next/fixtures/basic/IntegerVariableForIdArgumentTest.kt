package graphql.nadel.tests.next.fixtures.basic

import graphql.nadel.tests.next.NadelIntegrationTest

class IntegerVariableForIdArgumentTest : NadelIntegrationTest(
    query = """
        query IntegerId(${'$'}id: ID!) {
          echo(id: ${'$'}id)
        }
    """.trimIndent(),
    variables = mapOf("id" to 123),
    services = listOf(
        Service(
            name = "echo",
            overallSchema = """
                type Query {
                  echo(id: ID!): String!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("echo") { env ->
                        env.getArgument<String>("id")
                    }
                }
            },
        ),
    ),
)
