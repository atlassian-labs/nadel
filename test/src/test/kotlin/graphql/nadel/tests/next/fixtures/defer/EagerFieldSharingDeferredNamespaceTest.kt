package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

open class EagerFieldSharingDeferredNamespaceTest : NadelIntegrationTest(
    query = """
        query Jif45Direct(${'$'}issueKey: String!, ${'$'}cloudId: ID!) {
            jira {
                issueByKey(key: ${'$'}issueKey, cloudId: ${'$'}cloudId) {
                    key
                }
            }
            ...Deferred @defer(label: "Probe")
        }

        fragment Deferred on Query {
            jira {
                issueByKey(key: ${'$'}issueKey, cloudId: ${'$'}cloudId) {
                    issueId
                }
            }
        }
    """.trimIndent(),
    variables = mapOf(
        "issueKey" to "PERFP50MD6-1006",
        "cloudId" to "0e423c29-620a-411b-b342-e69579256785",
    ),
    services = listOf(
        Service(
            name = "jira",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    jira: Jira @namespaced
                }
                type Jira {
                    issueByKey(key: String!, cloudId: ID!): Issue
                }
                type Issue {
                    key: String
                    issueId: ID
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type.dataFetcher("jira") { _ ->
                            Any()
                        }
                    }
                    .type("Jira") { type ->
                        type.dataFetcher("issueByKey") { env ->
                            mapOf(
                                "key" to env.getArgument<String>("key"),
                                "issueId" to "12021",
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
    }
}
