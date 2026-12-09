package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class DeferredGroupWithOverlappingEagerFieldTest : NadelIntegrationTest(
    query = """
        query DeferredGroupWithOverlappingEagerField(${'$'}deferDetails: Boolean!) {
            item {
                id
            }
            ... @defer(if: ${'$'}deferDetails, label: "details") {
                item {
                    name
                }
                status
            }
        }
    """.trimIndent(),
    variables = mapOf("deferDetails" to true),
    services = listOf(
        Service(
            name = "items",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    item: Item
                    status: String
                }
                type Item {
                    id: ID!
                    name: String!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type
                        .dataFetcher("item") {
                            mapOf("id" to "item-1", "name" to "Item")
                        }
                        .dataFetcher("status") {
                            "ready"
                        }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .deferSupport { true }
            .batchRootFields { false }
            .batchNamespacedRootFields { false }
    }
}
