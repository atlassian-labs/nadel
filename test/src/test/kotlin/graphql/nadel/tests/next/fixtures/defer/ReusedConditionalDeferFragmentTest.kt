package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class ReusedConditionalDeferFragmentTest : NadelIntegrationTest(
    query = """
        query ReusedConditionalDeferFragment(${'$'}deferInner: Boolean!) {
            ... @defer(label: "first") {
                ...Shared
            }
            ... @defer(label: "second") {
                ...Shared
            }
        }
        fragment Shared on Query {
            ... @defer(if: ${'$'}deferInner) {
                item @skip(if: ${'$'}deferInner) {
                    id
                }
            }
        }
    """.trimIndent(),
    variables = mapOf(
        "deferInner" to false,
    ),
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
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("item") {
                        mapOf("id" to "1")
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
