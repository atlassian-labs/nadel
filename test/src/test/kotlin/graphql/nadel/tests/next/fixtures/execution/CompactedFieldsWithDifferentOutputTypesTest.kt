package graphql.nadel.tests.next.fixtures.execution

import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.nadel.tests.next.SimpleClassNameTypeResolver
import kotlin.test.assertEquals

/**
 * Equivalent selections compact even when their parent fields return different object types.
 * Printing one branch must not emit fragments for the other branch's return type.
 */
class CompactedFieldsWithDifferentOutputTypesTest : NadelIntegrationTest(
    query = """
        query CompactedSelections {
          items(limit: 2) {
            __typename
            ... on FirstItem {
              id
              details {
                value
              }
            }
            ... on SecondItem {
              id
              details {
                value
              }
            }
          }
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "items",
            overallSchema = """
                type Query {
                  items(limit: Int!): [Item!]!
                }

                union Item = FirstItem | SecondItem

                type FirstItem {
                  id: ID!
                  details: FirstDetails
                }

                type SecondItem {
                  id: ID!
                  details: SecondDetails
                }

                type FirstDetails {
                  value: String
                }

                type SecondDetails {
                  value: String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                data class FirstItem(val id: String, val details: Map<String, String>)
                data class SecondItem(val id: String, val details: Map<String, String>)

                val items = listOf(
                    FirstItem(id = "1", details = mapOf("value" to "first")),
                    SecondItem(id = "2", details = mapOf("value" to "second")),
                )
                wiring
                    .type("Query") { type ->
                        type.dataFetcher("items") { env ->
                            items.take(env.getArgument<Int>("limit")!!)
                        }
                    }
                    .type("Item") { type ->
                        type.typeResolver(SimpleClassNameTypeResolver)
                    }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints().newQueryFactory { true }
    }

    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        assertEquals(emptyList(), result.errors)
    }
}
