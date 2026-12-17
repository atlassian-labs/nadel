package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class DisabledDeferOverlappingFieldArgumentsTest : NadelIntegrationTest(
    query = """
        query DisabledDeferOverlappingFieldArguments(${'$'}deferItems: Boolean!) {
            aliasedCatalog: catalog {
                ...Items @defer(if: ${'$'}deferItems, label: "items")
                items(filter: { active: true }) @skip(if: ${'$'}deferItems) {
                    page(size: 10) {
                        totalCount
                    }
                }
            }
        }

        fragment Items on Catalog {
            items(filter: { active: true }) {
                page(size: 10) {
                    totalCount
                }
            }
        }
    """.trimIndent(),
    variables = mapOf("deferItems" to false),
    services = listOf(
        Service(
            name = "catalog",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    catalog: Catalog
                }
                type Catalog {
                    items(filter: ItemFilter): ItemCollection
                }
                input ItemFilter {
                    active: Boolean
                }
                type ItemCollection {
                    page(size: Int): ItemPage
                }
                type ItemPage {
                    totalCount: Int!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("catalog") {
                        mapOf(
                            "items" to mapOf(
                                "page" to mapOf("totalCount" to 1),
                            ),
                        )
                    }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .deferSupport { true }
            .newQueryFactory { true }
            .batchRootFields { false }
            .batchNamespacedRootFields { false }
    }
}
