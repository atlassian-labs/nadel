package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

/**
 * Shared fixture for [DeferredGroupWithEagerMemberNewFactoryTest],
 * [DeferredGroupWithEagerMemberLegacyFactoryTest], and
 * [DeferredGroupWithEagerMemberNewFactoryLegacyBehaviorTest].
 */
@Deprecated("Legacy defer compatibility coverage")
abstract class DeferredGroupWithEagerMemberTest : NadelIntegrationTest(
    query = """
        query DeferredGroupWithEagerMember {
            ... @defer(label: "redux") {
                jiraRedux: jira {
                    id
                }
                me {
                    id
                }
            }
            me {
                name
            }
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "accounts",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    me: User
                }
                type User {
                    id: ID!
                    name: String!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("me") {
                        mapOf("id" to "user-1", "name" to "Test User")
                    }
                }
            },
        ),
        Service(
            name = "jira",
            overallSchema = """
                type Query {
                    jira: Issue
                }
                type Issue {
                    id: ID!
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("jira") {
                        mapOf("id" to "issue-1")
                    }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .deferSupport { true }
            .batchRootFields { true }
            .newQueryFactory { true }
    }
}
