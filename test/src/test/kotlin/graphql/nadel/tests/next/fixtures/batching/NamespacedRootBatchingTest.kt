package graphql.nadel.tests.next.fixtures.batching

import graphql.GraphqlErrorBuilder
import graphql.execution.DataFetcherResult
import graphql.language.StringValue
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

class NamespacedRootBatchingOptInRootsNoneNamespacesNoneTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsNoneNamespacesServiceTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsNoneNamespacesGlobalTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsNoneNamespacesBothTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsServiceNamespacesNoneTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsServiceNamespacesServiceTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsServiceNamespacesGlobalTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsServiceNamespacesBothTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = false,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsGlobalNamespacesNoneTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsGlobalNamespacesServiceTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsGlobalNamespacesGlobalTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsGlobalNamespacesBothTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = false,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsBothNamespacesNoneTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsBothNamespacesServiceTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = false,
    batchNamespacedRootFieldsForService = true,
)

class NamespacedRootBatchingOptInRootsBothNamespacesGlobalTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = false,
)

class NamespacedRootBatchingOptInRootsBothNamespacesBothTest : NamespacedRootBatchingOptInsTest(
    batchRootFields = true,
    batchRootFieldsForService = true,
    batchNamespacedRootFields = true,
    batchNamespacedRootFieldsForService = true,
)

/**
 * Namespace and ordinary root batching each require both their global flag and their per-service opt-in.
 */
abstract class NamespacedRootBatchingOptInsTest(
    batchRootFields: Boolean,
    batchRootFieldsForService: Boolean,
    batchNamespacedRootFields: Boolean,
    batchNamespacedRootFieldsForService: Boolean,
) : NamespacedRootBatchingTest(
    query = """
        {
          first: service { issue(cloudId: "one") }
          second: service { issue(cloudId: "one") }
          flatOne: service_issue(cloudId: "one")
          flatTwo: service_issue(cloudId: "one")
        }
    """.trimIndent(),
    batchRootFields = object : NadelBatchRootFieldsHint {
        override fun invoke(): Boolean = batchRootFields

        override fun invoke(service: graphql.nadel.Service): Boolean {
            assertEquals("issues", service.name)
            return batchRootFieldsForService
        }
    },
    batchNamespacedRootFields = object : NadelBatchNamespacedRootFieldsHint {
        override fun invoke(): Boolean = batchNamespacedRootFields

        override fun invoke(service: graphql.nadel.Service): Boolean {
            assertEquals("issues", service.name)
            return batchNamespacedRootFieldsForService
        }
    },
)

class NamespacedRootBatchingDefaultsOffTest : NamespacedRootBatchingTest(
    query = """
        {
          first: service { issue }
          second: service { issue }
          flatOne: service_issue
          flatTwo: service_issue
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = null,
)

class NamespacedRootBatchingNamespaceOnlyTest : NamespacedRootBatchingTest(
    query = """
        {
          first: service { issue }
          second: service { issue }
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { false },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

/**
 * Child shard keys isolate different shards, mixed targets and unsharded fields.
 */
class NamespacedRootBatchingChildShardKeysTest : NamespacedRootBatchingTest(
    query = """
        {
          one: service { value: issue(cloudId: "one") }
          oneAgain: service { value: issue(cloudId: "one") }
          two: service { value: issue(cloudId: "two") }
          free: service { value: issue }
          freeAgain: service { value: issue }
          mixed: service { bound: issue(cloudId: "one") free: issue }
          different: service { one: issue(cloudId: "one") two: issue(cloudId: "two") }
          flatOne: service_issue(cloudId: "one")
          flatTwo: service_issue(cloudId: "two")
          flatFree: service_issue
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

class NamespacedRootBatchingAliasesFragmentsAndSkipsTest : NamespacedRootBatchingTest(
    query = """
        {
          first: service { ...IssueFields }
          second: service {
            same: issue(cloudId: "one") @include(if: true)
            skipped: issue(cloudId: "two") @skip(if: true)
            excluded: issue(cloudId: "two") @include(if: false)
          }
          empty: service { issue @skip(if: true) }
          same: service_issue(cloudId: "one")
          skippedRoot: service_issue(cloudId: "two") @skip(if: true)
        }
        fragment IssueFields on ServiceQuery {
          same: issue(cloudId: "one")
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

class NamespacedRootBatchingPartialErrorsTest : NamespacedRootBatchingTest(
    query = """
        {
          first: service { same: issue(cloudId: "one", fail: true) }
          second: service { same: issue(cloudId: "one") }
          same: service_issue(cloudId: "one")
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

abstract class NamespacedRootBatchingTest(
    @Language("GraphQL")
    query: String,
    private val batchRootFields: NadelBatchRootFieldsHint,
    private val batchNamespacedRootFields: NadelBatchNamespacedRootFieldsHint?,
) : NadelIntegrationTest(
    query = query,
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                type Query {
                  service: ServiceQuery @namespaced
                  service_issue(cloudId: String, fail: Boolean): String @renamed(from: "issue")
                  partitioned(ids: [ID!]!): [String] @partition(pathToPartitionArg: ["ids"])
                }
                type ServiceQuery {
                  issue(cloudId: String, fail: Boolean): String
                  partitioned(ids: [ID!]!): [String] @partition(pathToPartitionArg: ["ids"])
                }
                type Mutation {
                  service: ServiceMutation @namespaced
                  service_update(value: String!): String @renamed(from: "update")
                }
                type ServiceMutation {
                  update(value: String!): String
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
                            .dataFetcher("partitioned") { env -> env.getArgument<List<String>>("ids") }
                    }
                    .type("ServiceQuery") { type ->
                        type
                            .dataFetcher("issue", issueDataFetcher)
                            .dataFetcher("partitioned") { env -> env.getArgument<List<String>>("ids") }
                    }
                    .type("Mutation") { type ->
                        type
                            .dataFetcher("service") { emptyMap<String, Any?>() }
                            .dataFetcher("update") { env -> env.getArgument<String>("value") }
                    }
                    .type("ServiceMutation") { type ->
                        type.dataFetcher("update") { env -> env.getArgument<String>("value") }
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
            .also { hints ->
                batchNamespacedRootFields?.let { hints.batchNamespacedRootFields(it) }
            }
    }

    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .executionHooks(makeExecutionHooks())
    }
}

internal open class CloudIdBatchingHooks : NadelExecutionHooks {
    override fun getShardingTarget(
        executionContext: NadelExecutionContext,
        service: graphql.nadel.Service,
        field: ExecutableNormalizedField,
    ): Any? {
        return (field.normalizedArguments["cloudId"]?.value as? StringValue)?.value
    }
}
