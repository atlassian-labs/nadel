package graphql.nadel.tests.next.fixtures.batching

import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.ServiceExecution
import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.language.StringValue
import graphql.normalized.ExecutableNormalizedField
import kotlin.test.assertEquals

/**
 * Root fields owned by the same service but routed to different shards must NOT be batched together.
 *
 * Here [getShardingTarget] returns the field's `cloudId` argument as the (opaque) shard key, so:
 *  - `a` + `b` (cloudId "site-1") share a shard and batch into a single call
 *  - `c` (cloudId "site-2") is a different shard and is sent separately
 *
 * The snapshot therefore records TWO calls to the "issues" service: one for site-1 (a + b) and one
 * for site-2 (c).
 */
class BatchRootFieldsByShardTest : NadelIntegrationTest(
    query = """
        query {
          a: issueById(cloudId: "site-1") { id }
          b: issueById(cloudId: "site-1") { id }
          c: issueById(cloudId: "site-2") { id }
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                type Query {
                  issueById(cloudId: String!): Issue
                }
                type Issue {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type
                            .dataFetcher("issueById") { env ->
                                mapOf("id" to env.getArgument<String>("cloudId"))
                            }
                    }
            },
        ),
    ),
) {
    override fun makeServiceExecution(service: Service): ServiceExecution {
        val serviceExecution = super.makeServiceExecution(service)
        return ServiceExecution { parameters ->
            val fields = parameters.executableNormalizedFields
            val shard = fields.map { (it.normalizedArguments.getValue("cloudId").value as StringValue).value }.distinct().single()
            val expectedAliases = when (shard) {
                "site-1" -> listOf("a", "b")
                "site-2" -> listOf("c")
                else -> error("Unexpected shard: $shard")
            }
            assertEquals(expectedAliases, fields.map { it.resultKey })
            assertEquals(List(expectedAliases.size) { "issueById" }, fields.map { it.name })
            serviceExecution.execute(parameters)
        }
    }

    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .batchRootFields { true }
    }

    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .executionHooks(
                object : NadelExecutionHooks {
                    override fun getShardingTarget(
                        executionContext: NadelExecutionContext,
                        service: graphql.nadel.Service,
                        field: ExecutableNormalizedField,
                    ): Any? {
                        return (field.normalizedArguments.getValue("cloudId").value as StringValue).value
                    }
                },
            )
    }
}
