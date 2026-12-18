package graphql.nadel.tests.next.fixtures.batching

import graphql.GraphqlErrorBuilder
import graphql.execution.DataFetcherResult
import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.hints.NadelBatchNamespacedRootFieldsHint
import graphql.nadel.hints.NadelBatchRootFieldsHint
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.normalized.ExecutableNormalizedField
import graphql.schema.DataFetcher
import org.intellij.lang.annotations.Language
import kotlin.test.assertEquals

class NamespacedRootBatchingSharedNamespaceSearchNoneTest : NamespacedRootBatchingSharedNamespaceOptInsTest(
    batchRootFieldsForSearch = false,
    batchNamespacedRootFieldsForSearch = false,
)

class NamespacedRootBatchingSharedNamespaceSearchNamespacesTest : NamespacedRootBatchingSharedNamespaceOptInsTest(
    batchRootFieldsForSearch = false,
    batchNamespacedRootFieldsForSearch = true,
)

class NamespacedRootBatchingSharedNamespaceSearchRootsTest : NamespacedRootBatchingSharedNamespaceOptInsTest(
    batchRootFieldsForSearch = true,
    batchNamespacedRootFieldsForSearch = false,
)

class NamespacedRootBatchingSharedNamespaceSearchBothTest : NamespacedRootBatchingSharedNamespaceOptInsTest(
    batchRootFieldsForSearch = true,
    batchNamespacedRootFieldsForSearch = true,
)

/**
 * Shared namespaces use each service's own child shards and opt-ins.
 */
abstract class NamespacedRootBatchingSharedNamespaceOptInsTest(
    batchRootFieldsForSearch: Boolean,
    batchNamespacedRootFieldsForSearch: Boolean,
) : NamespacedRootBatchingSharedNamespaceTest(
    query = """
        {
          first: service { issue(cloudId: "one") search(cloudId: "two") }
          second: service { issue(cloudId: "one") search(cloudId: "two") }
          flatIssue: service_issue(cloudId: "one")
          flatSearch: service_search(cloudId: "two")
          flatSearchAgain: service_search(cloudId: "two")
        }
    """.trimIndent(),
    batchRootFields = object : NadelBatchRootFieldsHint {
        override fun invoke(): Boolean = true

        override fun invoke(service: graphql.nadel.Service): Boolean {
            return when (service.name) {
                "issues" -> true
                "search" -> batchRootFieldsForSearch
                else -> error("Unexpected service: ${service.name}")
            }
        }
    },
    batchNamespacedRootFields = object : NadelBatchNamespacedRootFieldsHint {
        override fun invoke(): Boolean = true

        override fun invoke(service: graphql.nadel.Service): Boolean {
            return when (service.name) {
                "issues" -> true
                "search" -> batchNamespacedRootFieldsForSearch
                else -> error("Unexpected service: ${service.name}")
            }
        }
    },
) {
    override fun makeExecutionHooks(): NadelExecutionHooks {
        return object : CloudIdBatchingHooks() {
            override fun getShardingTarget(
                executionContext: NadelExecutionContext,
                service: graphql.nadel.Service,
                field: ExecutableNormalizedField,
            ): Any? {
                val expectedService = when (field.name) {
                    "issue", "service_issue" -> "issues"
                    "search", "service_search" -> "search"
                    else -> error("Unexpected sharding field: ${field.name}")
                }
                assertEquals(expectedService, service.name)
                if (field.parent != null) {
                    assertEquals("service", field.parent.name)
                }
                return super.getShardingTarget(executionContext, service, field)
            }
        }
    }
}

/**
 * A shared namespace retains another service's data when one child fails.
 */
class NamespacedRootBatchingSharedNamespacePartialFailureTest : NamespacedRootBatchingSharedNamespaceTest(
    query = """
        {
          first: service {
            broken: issue(cloudId: "one", fail: true)
            healthy: search(cloudId: "two")
          }
          second: service { issue(cloudId: "one") search(cloudId: "two") }
          flat: service_issue(cloudId: "one")
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

abstract class NamespacedRootBatchingSharedNamespaceTest(
    @Language("GraphQL")
    query: String,
    private val batchRootFields: NadelBatchRootFieldsHint,
    private val batchNamespacedRootFields: NadelBatchNamespacedRootFieldsHint,
) : NadelIntegrationTest(
    query = query,
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                type Query {
                  service: ServiceQuery @namespaced
                  service_issue(cloudId: String, fail: Boolean): String @renamed(from: "issue")
                }
                type ServiceQuery {
                  issue(cloudId: String, fail: Boolean): String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                val issueDataFetcher = DataFetcher { env ->
                    if (env.getArgument<Boolean>("fail") == true) {
                        DataFetcherResult.newResult<String>()
                            .data(null)
                            .error(
                                GraphqlErrorBuilder.newError()
                                    .message("Issue lookup failed")
                                    .path(env.executionStepInfo.path.toList())
                                    .build(),
                            )
                            .build()
                    } else {
                        env.getArgument<String>("cloudId") ?: "unsharded"
                    }
                }

                wiring
                    .type("Query") { type ->
                        type
                            .dataFetcher("service") { emptyMap<String, Any?>() }
                            .dataFetcher("issue", issueDataFetcher)
                    }
                    .type("ServiceQuery") { type ->
                        type.dataFetcher("issue", issueDataFetcher)
                    }
            },
        ),
        Service(
            name = "search",
            overallSchema = """
                type Query {
                  service_search(cloudId: String): String @renamed(from: "search")
                }
                extend type ServiceQuery {
                  search(cloudId: String): String
                }
            """.trimIndent(),
            underlyingSchema = """
                type Query {
                  service: ServiceQuery
                  search(cloudId: String): String
                }
                type ServiceQuery {
                  search(cloudId: String): String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type
                            .dataFetcher("service") { emptyMap<String, Any?>() }
                            .dataFetcher("search") { env -> env.getArgument<String>("cloudId") ?: "unsharded" }
                    }
                    .type("ServiceQuery") { type ->
                        type.dataFetcher("search") { env -> env.getArgument<String>("cloudId") ?: "unsharded" }
                    }
            },
        ),
    ),
) {
    open fun makeExecutionHooks(): NadelExecutionHooks {
        return CloudIdBatchingHooks()
    }

    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .batchRootFields(batchRootFields)
            .batchNamespacedRootFields(batchNamespacedRootFields)
    }

    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .executionHooks(makeExecutionHooks())
    }
}
