package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class SeparateDeferDeliveryGroupsTest : NadelIntegrationTest(
    query = """
        query SeparateDeferDeliveryGroups {
            ... @defer(label: "first") {
                item {
                    id
                }
            }
            ...Second @defer(label: "second")
            ... @defer {
                unlabelled: item {
                    id
                }
            }
            # Enable once unique downstream labels distinguish unlabelled defer groups at the same path.
            # ... @defer {
            #     unlabelled: item {
            #         name
            #     }
            # }
        }
        fragment Second on Query {
            item {
                name
            }
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "items",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    item: Item
                }
                type Item {
                    id: ID!
                    name: String!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("item") {
                        mapOf("id" to "1", "name" to "item")
                    }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .deferSupport { true }
    }
}
