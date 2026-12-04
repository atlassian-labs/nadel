package graphql.nadel.tests.next.fixtures.batching

import graphql.GraphqlErrorBuilder
import graphql.util.TreeTransformerUtil.changeNode
import graphql.util.TraverserContext
import graphql.util.TraversalControl
import graphql.execution.ValuesResolver
import graphql.GraphQLContext
import graphql.schema.InputValueWithState
import java.util.Locale
import graphql.schema.idl.ScalarInfo
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLList
import graphql.schema.GraphQLInputType
import graphql.language.VariableReference
import graphql.language.OperationDefinition
import graphql.language.NodeVisitorStub
import graphql.language.Node
import graphql.language.AstTransformer
import graphql.execution.DataFetcherResult
import graphql.language.AstPrinter
import graphql.util.TreeTransformerUtil.changeNode
import graphql.util.TraverserContext
import graphql.util.TraversalControl
import graphql.execution.ValuesResolver
import graphql.GraphQLContext
import graphql.schema.InputValueWithState
import java.util.Locale
import graphql.schema.idl.ScalarInfo
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLList
import graphql.schema.GraphQLInputType
import graphql.language.VariableReference
import graphql.language.OperationDefinition
import graphql.language.NodeVisitorStub
import graphql.language.Node
import graphql.language.AstTransformer
import graphql.language.AstSorter
import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.Service
import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.hints.NadelBatchNamespacedRootFieldsHint
import graphql.nadel.hints.NadelBatchRootFieldsHint
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.nadel.tests.next.TestExecutionCapture
import graphql.normalized.ExecutableNormalizedField
import graphql.parser.Parser
import graphql.schema.DataFetchingEnvironment
import kotlin.test.assertEquals

internal suspend fun executeNamespacedQuery(
    query: String,
    rootHint: NadelBatchRootFieldsHint = NadelBatchRootFieldsHint { true },
    namespaceHint: NadelBatchNamespacedRootFieldsHint? = NadelBatchNamespacedRootFieldsHint { true },
    services: List<NadelIntegrationTest.Service> = listOf(namespacedBatchingService()),
    hooks: NadelExecutionHooks = CloudIdBatchingHooks(),
): TestExecutionCapture {
    return object : NadelIntegrationTest(query = query, services = services) {
        override fun makeExecutionHints(): NadelExecutionHints.Builder {
            return super.makeExecutionHints()
                .batchRootFields(rootHint)
                .also { hints ->
                    namespaceHint?.let { hints.batchNamespacedRootFields(it) }
                }
        }

        override fun makeNadel(): Nadel.Builder {
            return super.makeNadel().executionHooks(hooks)
        }
    }.capture()
}

internal open class CloudIdBatchingHooks : NadelExecutionHooks {
    override fun getShardingTarget(
        executionContext: NadelExecutionContext,
        service: Service,
        field: ExecutableNormalizedField,
    ): Any? {
        return (field.normalizedArguments["cloudId"]?.value as? graphql.language.StringValue)?.value
    }
}

internal fun namespacedBatchingService(): NadelIntegrationTest.Service {
    return NadelIntegrationTest.Service(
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
            wiring
                .type("Query") { type ->
                    type
                        .dataFetcher("service") { emptyMap<String, Any?>() }
                        .dataFetcher("issue", ::fetchIssue)
                        .dataFetcher("partitioned") { env -> env.getArgument<List<String>>("ids") }
                }
                .type("ServiceQuery") { type ->
                    type
                        .dataFetcher("issue", ::fetchIssue)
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
    )
}

private fun fetchIssue(env: DataFetchingEnvironment): Any? {
    return if (env.getArgument<Boolean>("fail") == true) {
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

internal fun assertBatchingQueries(capture: TestExecutionCapture, vararg queries: String) {
    assertBatchingServiceQueries(capture, mapOf("issues" to queries.toList()))
}

internal fun assertBatchingServiceQueries(
    capture: TestExecutionCapture,
    queries: Map<String, List<String>>,
) {
    fun canonical(query: String, variables: Map<String, Any?> = emptyMap()): String {
        val document = Parser.parse(query)
        val definitions = document.getDefinitionsOfType(OperationDefinition::class.java)
            .flatMap { it.variableDefinitions }.associateBy { it.name }
        fun inputType(type: graphql.language.Type<*>): GraphQLInputType {
            return when (type) {
                is graphql.language.TypeName -> requireNotNull(ScalarInfo.GRAPHQL_SPECIFICATION_SCALARS.singleOrNull { it.name == type.name }) {
                    "Batching query comparisons require an explicit codec for ${type.name}"
                }
                is graphql.language.ListType -> GraphQLList.list(inputType(type.type))
                is graphql.language.NonNullType -> GraphQLNonNull.nonNull(inputType(type.type))
                else -> error("Unsupported variable type $type")
            }
        }
        val literalDocument = AstTransformer().transform(document, object : NodeVisitorStub() {
            override fun visitVariableReference(node: VariableReference, context: TraverserContext<Node<*>>): TraversalControl {
                val definition = definitions.getValue(node.name)
                return changeNode(context, ValuesResolver.valueToLiteral(InputValueWithState.newExternalValue(variables.getValue(node.name)), inputType(definition.type), GraphQLContext.getDefault(), Locale.ROOT))
            }

            override fun visitOperationDefinition(node: OperationDefinition, context: TraverserContext<Node<*>>): TraversalControl {
                return changeNode(context, node.transform { it.variableDefinitions(emptyList()) })
            }
        })
        return AstPrinter.printAst(AstSorter().sort(literalDocument))
    }

    assertEquals(
        queries.mapValues { (_, documents) -> documents.map { canonical(it) }.sorted() },
        capture.calls.filterNot { it.service == "__introspection" }.groupBy { it.service }
            .mapValues { (_, calls) -> calls.map { canonical(it.query, it.variables) }.sorted() },
    )
}

internal fun assertBatchingData(capture: TestExecutionCapture, expected: Map<String, Any?>) {
    val result = requireNotNull(capture.result)
    assertEquals(emptyList(), result.errors)
    assertEquals(expected, result.getData())
}
