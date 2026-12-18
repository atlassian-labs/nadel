package graphql.nadel.tests.next.fixtures.batching

import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.engine.transform.partition.NadelPartitionTransformHook
import graphql.nadel.hints.NadelBatchNamespacedRootFieldsHint
import graphql.nadel.hints.NadelBatchRootFieldsHint
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.hooks.ServiceOrError
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.nadel.tests.next.fixtures.partition.hooks.RoutingBasedPartitionTransformHook
import graphql.normalized.ExecutableNormalizedField
import org.intellij.lang.annotations.Language
import kotlin.test.assertEquals

/**
 * A partitioned namespace stays separate while other namespace wrappers and roots batch.
 */
class NamespacedRootBatchingPartitionedNamespaceTest : NamespacedRootBatchingPartitionedTest(
    query = """
        {
          split: service { partitioned(ids: ["one:A", "two:B"]) }
          first: service { issue }
          second: service { issue }
          flat: service_issue
        }
    """.trimIndent(),
    batchNamespacedRootFields = true,
)

class NamespacedRootBatchingPartitionedRootsNamespacesOffTest : NamespacedRootBatchingPartitionedRootsTest(
    batchNamespacedRootFields = false,
)

class NamespacedRootBatchingPartitionedRootsNamespacesOnTest : NamespacedRootBatchingPartitionedRootsTest(
    batchNamespacedRootFields = true,
)

/**
 * Partitioned query roots stay separate regardless of namespace batching.
 */
abstract class NamespacedRootBatchingPartitionedRootsTest(
    batchNamespacedRootFields: Boolean,
) : NamespacedRootBatchingPartitionedTest(
    query = """
        {
          partitioned(ids: ["one:A", "two:B"])
          flat: service_issue
          first: service { issue }
          second: service { issue }
          reversed: partitioned(ids: ["two:B", "one:A"])
        }
    """.trimIndent(),
    batchNamespacedRootFields = batchNamespacedRootFields,
)

abstract class NamespacedRootBatchingPartitionedTest(
    @Language("GraphQL")
    query: String,
    batchNamespacedRootFields: Boolean,
) : NamespacedRootBatchingTest(
    query = query,
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { batchNamespacedRootFields },
) {
    override fun makeExecutionHooks(): NadelExecutionHooks {
        return object : CloudIdBatchingHooks() {
            override fun partitionTransformerHook(): NadelPartitionTransformHook {
                return RoutingBasedPartitionTransformHook()
            }
        }
    }
}

class NamespacedRootBatchingPartitionedMutationNamespacesOffTest : NamespacedRootBatchingPartitionedMutationTest(
    batchNamespacedRootFields = false,
)

class NamespacedRootBatchingPartitionedMutationNamespacesOnTest : NamespacedRootBatchingPartitionedMutationTest(
    batchNamespacedRootFields = true,
)

/**
 * A partitioned mutation keeps its existing batch regardless of namespace batching.
 */
abstract class NamespacedRootBatchingPartitionedMutationTest(
    private val batchNamespacedRootFields: Boolean,
) : NadelIntegrationTest(
    query = """
        mutation {
          partitioned(ids: ["one:A", "two:B"])
          update(value: "three")
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                type Query { unused: String }
                type Mutation {
                  partitioned(ids: [ID!]!): [String] @partition(pathToPartitionArg: ["ids"])
                  update(value: String!): String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Mutation") { type ->
                    type
                        .dataFetcher("partitioned") { env -> env.getArgument<List<String>>("ids") }
                        .dataFetcher("update") { env -> env.getArgument<String>("value") }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .batchRootFields { true }
            .batchNamespacedRootFields { batchNamespacedRootFields }
    }

    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .executionHooks(
                object : CloudIdBatchingHooks() {
                    override fun partitionTransformerHook(): NadelPartitionTransformHook {
                        return RoutingBasedPartitionTransformHook()
                    }
                },
            )
    }
}

class NamespacedRootBatchingMutationNamespacesOffTest : NamespacedRootBatchingMutationTest(
    batchNamespacedRootFields = false,
)

class NamespacedRootBatchingMutationNamespacesOnTest : NamespacedRootBatchingMutationTest(
    batchNamespacedRootFields = true,
)

/**
 * The namespace flag does not change mutation requests or ordinary mutation batching.
 */
abstract class NamespacedRootBatchingMutationTest(
    batchNamespacedRootFields: Boolean,
) : NamespacedRootBatchingTest(
    query = """
        mutation {
          first: service { update(value: "one") }
          second: service { update(value: "two") }
          flatOne: service_update(value: "three")
          flatTwo: service_update(value: "four")
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { batchNamespacedRootFields },
)

/**
 * Introspection stays local while service selections batch.
 */
class NamespacedRootBatchingIntrospectionTest : NamespacedRootBatchingTest(
    query = """
        {
          rootType: __typename
          first: service { namespaceType: __typename issue }
          second: service { issue }
          typeOnly: service { name: __typename }
          flat: service_issue
        }
    """.trimIndent(),
    batchRootFields = NadelBatchRootFieldsHint { true },
    batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { true },
)

/**
 * Dynamic roots and namespaces containing dynamic children stay separate.
 */
class NamespacedRootBatchingDynamicServiceResolutionTest : NadelIntegrationTest(
    query = """
        {
          dynamic: service { node(id: "child") { id } }
          first: service { plain }
          second: service { plain }
          top: node(id: "root") { id }
          plain
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "issues",
            overallSchema = """
                directive @dynamicServiceResolution on FIELD_DEFINITION
                type Query {
                  service: ServiceQuery @namespaced
                  node(id: ID!): Node @dynamicServiceResolution
                  plain: String
                }
                type ServiceQuery {
                  node(id: ID!): Node @dynamicServiceResolution
                  plain: String
                }
                interface Node { id: ID! }
                type Item implements Node { id: ID! }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                for (typeName in listOf("Query", "ServiceQuery")) {
                    wiring.type(typeName) { type ->
                        type
                            .dataFetcher("plain") { "ok" }
                            .dataFetcher("node") { env -> mapOf("id" to env.getArgument<String>("id")) }
                    }
                }
                wiring.type("Query") { type -> type.dataFetcher("service") { emptyMap<String, Any?>() } }
                wiring.type("Node") { type -> type.typeResolver { env -> env.schema.getObjectType("Item") } }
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
                    override fun resolveServiceForField(
                        services: List<graphql.nadel.Service>,
                        executableNormalizedField: ExecutableNormalizedField,
                    ): ServiceOrError {
                        assertEquals("top", executableNormalizedField.resultKey)
                        return ServiceOrError(services.single(), null)
                    }
                },
            )
    }
}
