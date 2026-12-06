package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class NestedDeferWithIfFalseTest : NadelIntegrationTest(
    query = """
        query NestedDeferWithIfFalse(${'$'}deferInner: Boolean!) {
            ... @defer(label: "literalOuter") {
                ... @defer(if: false, label: "literalInner") {
                    literal: item {
                        id
                    }
                }
            }
            ... @defer(label: "variableOuter") {
                ... @defer(if: ${'$'}deferInner, label: "variableInner") {
                    variable: item @skip(if: ${'$'}deferInner) {
                        name
                    }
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
