package graphql.nadel.tests.next.fixtures.execution

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class MergedFieldVariablePrintingTest : NadelIntegrationTest(
    query = """
        query MergedFieldVariables(${'$'}issueKey: String!, ${'$'}cloudId: ID!) {
            jira {
                issueByKey(key: ${'$'}issueKey, cloudId: ${'$'}cloudId) {
                    key
                }
            }
            ... @defer(label: "details") {
                jira {
                    issueByKey(key: ${'$'}issueKey, cloudId: ${'$'}cloudId) {
                        issueId
                    }
                }
            }
        }
    """.trimIndent(),
    variables = mapOf(
        "issueKey" to "TEST-1",
        "cloudId" to "cloud-1",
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
                    key: String!
                    issueId: ID!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type.dataFetcher("jira") {
                            Any()
                        }
                    }
                    .type("Jira") { type ->
                        type.dataFetcher("issueByKey") { env ->
                            mapOf(
                                "key" to env.getArgument<String>("key"),
                                "issueId" to "issue-1",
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
            .batchNamespacedRootFields { true }
            .newQueryFactory { true }
    }
}
