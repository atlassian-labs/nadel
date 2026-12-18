package graphql.nadel.tests.next.fixtures.batching

import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.language.StringValue
import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.hints.NadelBatchNamespacedRootFieldsHint
import graphql.nadel.hints.NadelBatchRootFieldsHint
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.normalized.ExecutableNormalizedField
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Fresh opaque shard targets keep ambiguous fields separate from concrete and null targets.
 */
class NamespacedRootBatchingOpaqueShardTargetsTest : NamespacedRootBatchingTest(
    query = """
        {
          ambiguous: service { issue(cloudId: "ambiguous") }
          alsoAmbiguous: service { issue(cloudId: "ambiguous") }
          free: service { issue }
          flatFree: service_issue
          bound: service { issue(cloudId: "one") }
          flatBound: service_issue(cloudId: "one")
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
) {
    override fun makeExecutionHooks(): NadelExecutionHooks {
        return object : CloudIdBatchingHooks() {
            override fun getShardingTarget(
                executionContext: NadelExecutionContext,
                service: graphql.nadel.Service,
                field: ExecutableNormalizedField,
            ): Any? {
                val target = super.getShardingTarget(executionContext, service, field)
                return if (target == "ambiguous") Any() else target
            }
        }
    }
}

/**
 * With namespace batching disabled the shard hook is never called for namespace children.
 */
class NamespacedRootBatchingDisabledSkipsChildShardHookTest : NamespacedRootBatchingTest(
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
) {
    private val inspectedFields = ConcurrentLinkedQueue<String>()

    override fun makeExecutionHooks(): NadelExecutionHooks {
        return object : CloudIdBatchingHooks() {
            override fun getShardingTarget(
                executionContext: NadelExecutionContext,
                service: graphql.nadel.Service,
                field: ExecutableNormalizedField,
            ): Any? {
                assertNull(field.parent)
                inspectedFields.add(field.name)
                return super.getShardingTarget(executionContext, service, field)
            }
        }
    }

    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        assertEquals(listOf("service_issue", "service_issue"), inspectedFields.toList())
    }
}

/**
 * Child shard hooks can read routing arguments inherited from namespace wrappers.
 */
class NamespacedRootBatchingInheritedRoutingArgumentsTest : NadelIntegrationTest(
    query = """
        {
          first: service(cloudId: "one") { issue }
          second: service(cloudId: "one") { issue }
          other: service(cloudId: "two") { issue }
          flat: service_issue(cloudId: "one")
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                type Query {
                  service(cloudId: String): ServiceQuery @namespaced
                  service_issue(cloudId: String): String @renamed(from: "issue")
                }
                type ServiceQuery { issue: String }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type
                            .dataFetcher("service") { env -> mapOf("cloudId" to env.getArgument<String>("cloudId")) }
                            .dataFetcher("issue") { env -> env.getArgument<String>("cloudId") }
                    }
                    .type("ServiceQuery") { type ->
                        type.dataFetcher("issue") { env ->
                            requireNotNull(env.getSource<Map<String, String?>>())["cloudId"]
                        }
                    }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .batchRootFields { true }
            .batchNamespacedRootFields { true }
    }

    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .executionHooks(
                object : CloudIdBatchingHooks() {
                    override fun getShardingTarget(
                        executionContext: NadelExecutionContext,
                        service: graphql.nadel.Service,
                        field: ExecutableNormalizedField,
                    ): Any? {
                        return (field.parent?.normalizedArguments?.get("cloudId")?.value as? StringValue)?.value
                            ?: super.getShardingTarget(executionContext, service, field)
                    }
                },
            )
    }
}
