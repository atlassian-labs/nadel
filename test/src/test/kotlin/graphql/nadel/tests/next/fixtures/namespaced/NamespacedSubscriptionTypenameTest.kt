package graphql.nadel.tests.next.fixtures.namespaced

import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.AstPrinter
import graphql.language.Field
import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.NadelServiceExecutionResultImpl
import graphql.nadel.ServiceExecution
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.hints.NadelNamespacedSubscriptionTypenameHint
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.nadel.tests.transforms.RemoveFieldTestTransform
import org.intellij.lang.annotations.Language
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.assertTrue

/**
 * Regression test for a subscription losing its data when it selects `__typename` under a `@namespaced` field.
 *
 * The namespace's `__typename` went to the introspection service, which can't execute a subscription and returns
 * nothing for one. The missing `__typename` then nulled the namespace, and a non-null namespace nulled the
 * whole response, without an error. The same subscription worked without `@namespaced`.
 *
 * With [NadelExecutionHints.namespacedSubscriptionTypename] on, the `__typename` goes to the service of the field
 * subscribed to.
 */
class NamespacedSubscriptionTypenameTest : NamespacedSubscriptionTypename(
    query = """
        subscription {
          commentsApi {
            __typename
            onCommentUpdated(id: "C1") {
              id
            }
          }
        }
    """.trimIndent(),
    subscribedField = "onCommentUpdated",
    services = listOf(
        Service(
            name = "comments",
            overallSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi! @namespaced
                }
                type CommentsApi {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
    ),
)

/**
 * With the hint off the `__typename` still goes to the introspection service, so the subscription loses its data.
 */
class NamespacedSubscriptionTypenameHintOffTest : NamespacedSubscriptionTypename(
    query = """
        subscription {
          commentsApi {
            __typename
            onCommentUpdated(id: "C1") {
              id
            }
          }
        }
    """.trimIndent(),
    subscribedField = "onCommentUpdated",
    hint = NadelNamespacedSubscriptionTypenameHint { false },
    services = listOf(
        Service(
            name = "comments",
            overallSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi! @namespaced
                }
                type CommentsApi {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
    ),
) {
    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        assertTrue(result.errors.isEmpty())
        assertTrue(calledServices == listOf("comments"))
        assertTrue(result.getData<Any?>() == null)
    }
}

/**
 * The `__typename` goes to the service that owns the field subscribed to, not to the one that declares the
 * namespace, so only one service is called. The hint is asked about that service too.
 */
class NamespacedSubscriptionTypenameAcrossServicesTest : NamespacedSubscriptionTypename(
    query = """
        subscription {
          commentsApi {
            __typename
            onReactionAdded(id: "R1") {
              id
            }
          }
        }
    """.trimIndent(),
    subscribedField = "onReactionAdded",
    subscribedFieldService = "reactions",
    hint = NadelNamespacedSubscriptionTypenameHint { service -> service.name == "reactions" },
    services = listOf(
        Service(
            name = "comments",
            overallSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi! @namespaced
                }
                type CommentsApi {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
        Service(
            name = "reactions",
            overallSchema = """
                extend type CommentsApi {
                  onReactionAdded(id: ID): Reaction
                }
                type Reaction {
                  id: ID
                }
            """.trimIndent(),
            underlyingSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi!
                }
                type CommentsApi {
                  onReactionAdded(id: ID): Reaction
                }
                type Reaction {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
    ),
)

/**
 * The service answers with its own name for the namespace type, and the result has the overall one.
 */
class NamespacedSubscriptionTypenameIsRenamedTest : NamespacedSubscriptionTypename(
    query = """
        subscription {
          commentsApi {
            __typename
            onCommentUpdated(id: "C1") {
              id
            }
          }
        }
    """.trimIndent(),
    subscribedField = "onCommentUpdated",
    underlyingNamespaceTypeName = "CommentSubscriptions",
    services = listOf(
        Service(
            name = "comments",
            overallSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi! @namespaced
                }
                type CommentsApi @renamed(from: "CommentSubscriptions") {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            underlyingSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentSubscriptions!
                }
                type CommentSubscriptions {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
    ),
)

/**
 * When a transform removes the field subscribed to, only the `__typename` is left, so no service is called. The
 * result is the removal's error and a null namespace, the same as without the `__typename`.
 */
class NamespacedSubscriptionTypenameWithRemovedFieldTest : NamespacedSubscriptionTypename(
    query = """
        subscription {
          commentsApi {
            __typename
            onCommentUpdated(id: "C1") {
              id
            }
          }
        }
    """.trimIndent(),
    subscribedField = "onCommentUpdated",
    services = listOf(
        Service(
            name = "comments",
            overallSchema = """
                directive @toBeDeleted on FIELD_DEFINITION
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi @namespaced
                }
                type CommentsApi {
                  onCommentUpdated(id: ID): Comment @toBeDeleted
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            underlyingSchema = """
                type Query {
                  echo: String
                }
                type Subscription {
                  commentsApi: CommentsApi
                }
                type CommentsApi {
                  onCommentUpdated(id: ID): Comment
                }
                type Comment {
                  id: ID
                }
            """.trimIndent(),
            runtimeWiring = { },
        ),
    ),
) {
    override fun makeNadel(): Nadel.Builder {
        return super.makeNadel()
            .transforms(listOf(RemoveFieldTestTransform()))
    }

    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        assertTrue(result.errors.single().message.contains("has been removed by RemoveFieldTestTransform"))
        assertTrue(calledServices.isEmpty())
        assertTrue(result.getData<JsonMap>()["commentsApi"] == null)
    }
}

abstract class NamespacedSubscriptionTypename(
    @Language("GraphQL")
    query: String,
    private val subscribedField: String,
    private val subscribedFieldService: String = "comments",
    private val underlyingNamespaceTypeName: String = "CommentsApi",
    private val hint: NadelNamespacedSubscriptionTypenameHint = NadelNamespacedSubscriptionTypenameHint { true },
    services: List<Service>,
) : NadelIntegrationTest(
    query = query,
    services = services,
) {
    protected val calledServices: MutableList<String> = CopyOnWriteArrayList()

    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .namespacedSubscriptionTypename(hint)
    }

    /**
     * graphql-java can't execute a subscription without a publisher, so this answers the fields that the service
     * is asked for. `id` says which service was called, and with what query.
     */
    override fun makeServiceExecution(service: Service): ServiceExecution {
        return ServiceExecution { parameters ->
            calledServices.add(service.name)

            val namespace = parameters.operationDefinition.selectionSet
                .getSelectionsOfType(Field::class.java)
                .single()
            val namespaceData = namespace.selectionSet
                .getSelectionsOfType(Field::class.java)
                .associateTo(LinkedHashMap<String, Any?>()) { field ->
                    field.resultKey to if (field.name == TypeNameMetaFieldDef.name) {
                        underlyingNamespaceTypeName
                    } else {
                        mutableMapOf("id" to "${service.name}: ${AstPrinter.printAstCompact(parameters.query)}")
                    }
                }

            CompletableFuture.completedFuture(
                NadelServiceExecutionResultImpl(
                    data = mutableMapOf(namespace.resultKey to namespaceData),
                ),
            )
        }
    }

    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        assertTrue(result.errors.isEmpty())
        assertTrue(calledServices == listOf(subscribedFieldService))

        val namespace = result.getData<JsonMap?>()?.get("commentsApi") as JsonMap?
        assertTrue(namespace?.get("__typename") == "CommentsApi")
        assertTrue(namespace?.get(subscribedField) != null)
    }
}
