package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class InheritedDeferFragmentsTest : NadelIntegrationTest(
    query = """
        query InheritedDeferFragments {
            ...NamedOuter @defer(label: "namedNamed")
            ...NamedInlineOuter @defer(label: "namedInline")
            ... @defer(label: "inlineNamed") {
                ...NamedInner
            }
            ... @defer(label: "inlineInline") {
                ... on Query {
                    inlineInline: item {
                        id
                    }
                }
            }
        }
        fragment NamedOuter on Query {
            ...NamedNamedInner
        }
        fragment NamedNamedInner on Query {
            namedNamed: item {
                id
            }
        }
        fragment NamedInlineOuter on Query {
            ... on Query {
                namedInline: item {
                    id
                }
            }
        }
        fragment NamedInner on Query {
            inlineNamed: item {
                id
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
