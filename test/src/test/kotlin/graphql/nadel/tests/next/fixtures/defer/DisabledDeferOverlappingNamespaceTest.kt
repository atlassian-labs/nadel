package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import graphql.nadel.tests.next.NadelIntegrationTest

class DisabledDeferOverlappingNamespaceTest : NadelIntegrationTest(
    query = """
        query DisabledDeferOverlappingNamespace(${'$'}deferLayout: Boolean!) {
            ...Layout @defer(if: ${'$'}deferLayout, label: "layout")
            jira {
                issueByKey {
                    id
                    project {
                        name
                    }
                }
            }
        }

        fragment Layout on Query {
            jira {
                issueByKey {
                    id
                    canBeExported
                    fields {
                        fieldId
                        fieldConfig {
                            isEditable
                        }
                    }
                    project {
                        key
                    }
                }
            }
        }
    """.trimIndent(),
    variables = mapOf("deferLayout" to false),
    services = listOf(
        Service(
            name = "jira",
            overallSchema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

                type Query {
                    jira: Jira @namespaced
                }
                type Jira {
                    issueByKey: Issue
                }
                type Issue {
                    id: ID!
                    canBeExported: Boolean!
                    fields: [IssueField!]!
                    project: Project!
                }
                type IssueField {
                    fieldId: String!
                    fieldConfig: FieldConfig!
                }
                type FieldConfig {
                    isEditable: Boolean!
                }
                type Project {
                    key: String!
                    name: String!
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
                        type.dataFetcher("issueByKey") {
                            mapOf(
                                "id" to "issue-1",
                                "canBeExported" to true,
                                "fields" to listOf(
                                    mapOf(
                                        "fieldId" to "description",
                                        "fieldConfig" to mapOf("isEditable" to true),
                                    ),
                                ),
                                "project" to mapOf(
                                    "key" to "PROJ",
                                    "name" to "Project",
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
    }
}
