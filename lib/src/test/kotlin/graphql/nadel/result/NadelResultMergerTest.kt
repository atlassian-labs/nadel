package graphql.nadel.result

import graphql.GraphQLContext
import graphql.nadel.NadelServiceExecutionResultImpl
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.query.NadelOperationFactory
import graphql.parser.Parser
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertSame

class NadelResultMergerTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            directive @namespaced on FIELD_DEFINITION

            type Query {
                optional: String
                required: String!
                namespace: Namespace @namespaced
            }
            type Namespace {
                optional: String
                required: String!
            }
        """.trimIndent(),
    )

    @TestFactory
    fun `merges initial results without nulling omitted deferred fields`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val data: JsonMap,
            val expectedData: JsonMap?,
            val deferSupport: Boolean = true,
        )

        fun execute(testCase: TestCase) {
            // Given
            val operation = NadelOperationFactory(
                schema = schema,
                document = Parser().parseDocument(testCase.query),
                operationName = null,
                maxFieldCount = Int.MAX_VALUE,
                maxDepthCount = Int.MAX_VALUE,
                deferSupport = testCase.deferSupport,
                cache = null,
                legacyDeferMerging = false,
            ).create().makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val serviceResult = NadelServiceExecutionResultImpl(data = testCase.data.toMutableMap())

            // When
            val result = NadelResultMerger.mergeResults(operation.topLevelFields, schema, listOf(serviceResult))

            // Then
            assertEquals(testCase.expectedData, result.getData<JsonMap?>())
        }

        return listOf(
            TestCase(
                name = "omitted deferred non-null root",
                query = "{ optional ... @defer { required } }",
                data = mapOf("optional" to "value"),
                expectedData = mapOf("optional" to "value"),
            ),
            TestCase(
                name = "omitted deferred nullable root",
                query = "{ required ... @defer { optional } }",
                data = mapOf("required" to "value"),
                expectedData = mapOf("required" to "value"),
            ),
            TestCase(
                name = "omitted deferred aliased root",
                query = "{ optional ... @defer { result: required } }",
                data = mapOf("optional" to "value"),
                expectedData = mapOf("optional" to "value"),
            ),
            TestCase(
                name = "explicit null deferred non-null root",
                query = "{ optional ... @defer { required } }",
                data = mapOf("optional" to "value", "required" to null),
                expectedData = null,
            ),
            TestCase(
                name = "explicit null deferred nullable root",
                query = "{ required ... @defer { optional } }",
                data = mapOf("required" to "value", "optional" to null),
                expectedData = mapOf("required" to "value", "optional" to null),
            ),
            TestCase(
                name = "defer if false still requires non-null root",
                query = "{ optional ... @defer(if: false) { required } }",
                data = mapOf("optional" to "value"),
                expectedData = null,
            ),
            TestCase(
                name = "disabled defer support still requires non-null root",
                query = "{ optional ... @defer { required } }",
                data = mapOf("optional" to "value"),
                expectedData = null,
                deferSupport = false,
            ),
            TestCase(
                name = "missing non-deferred nullable root is null",
                query = "{ optional required }",
                data = mapOf("required" to "value"),
                expectedData = mapOf("optional" to null, "required" to "value"),
            ),
            TestCase(
                name = "omitted deferred namespaced child",
                query = "{ namespace { optional ... @defer { required } } }",
                data = mapOf("namespace" to mutableMapOf("optional" to "value")),
                expectedData = mapOf("namespace" to mapOf("optional" to "value")),
            ),
            TestCase(
                name = "typename is preserved when other namespaced children are deferred",
                query = "{ namespace { __typename ... @defer { required } } }",
                data = mapOf("namespace" to mutableMapOf("__typename" to "Namespace")),
                expectedData = mapOf("namespace" to mapOf("__typename" to "Namespace")),
            ),
            TestCase(
                name = "empty namespace is preserved when all children are deferred",
                query = "{ namespace { ... @defer { required } } }",
                data = mapOf("namespace" to mutableMapOf<String, Any?>()),
                expectedData = mapOf("namespace" to emptyMap<String, Any?>()),
            ),
            TestCase(
                name = "omitted deferred namespace",
                query = "{ optional ... @defer { namespace { required } } }",
                data = mapOf("optional" to "value"),
                expectedData = mapOf("optional" to "value"),
            ),
            TestCase(
                name = "explicit null deferred non-null namespaced child",
                query = "{ namespace { optional ... @defer { required } } }",
                data = mapOf("namespace" to mutableMapOf("optional" to "value", "required" to null)),
                expectedData = mapOf("namespace" to null),
            ),
            TestCase(
                name = "defer if false still requires non-null namespaced child",
                query = "{ namespace { optional ... @defer(if: false) { required } } }",
                data = mapOf("namespace" to mutableMapOf("optional" to "value")),
                expectedData = mapOf("namespace" to null),
            ),
            // These commented out tests describe expected behavior but they are bugged by the query representation
            // TestCase(
            //     name = "non-deferred selection of deferred root is still required",
            //     query = "{ optional required ... @defer { required } }",
            //     data = mapOf("optional" to "value"),
            //     expectedData = null,
            // ),
            // TestCase(
            //     name = "non-deferred selection after deferred root is still required",
            //     query = "{ optional ... @defer { required } required }",
            //     data = mapOf("optional" to "value"),
            //     expectedData = null,
            // ),
            // TestCase(
            //     name = "non-deferred selection of deferred namespaced child is still required",
            //     query = "{ namespace { optional required ... @defer { required } } }",
            //     data = mapOf("namespace" to mutableMapOf("optional" to "value")),
            //     expectedData = mapOf("namespace" to null),
            // ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `merges namespaced results without requiring artificial fields`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val data: JsonMap,
            val expectedData: JsonMap,
        )

        fun execute(testCase: TestCase) {
            // Given
            val operation = NadelOperationFactory(
                schema = schema,
                document = Parser().parseDocument(testCase.query),
                operationName = null,
                maxFieldCount = Int.MAX_VALUE,
                maxDepthCount = Int.MAX_VALUE,
                deferSupport = true,
                cache = null,
                legacyDeferMerging = false,
            ).create().makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val serviceResult = NadelServiceExecutionResultImpl(data = testCase.data.toMutableMap())

            // When
            val result = NadelResultMerger.mergeResults(operation.topLevelFields, schema, listOf(serviceResult))

            // Then
            assertEquals(testCase.expectedData, result.getData<JsonMap?>())
        }

        return listOf(
            TestCase(
                name = "removed placeholder leaves an empty namespace",
                query = "{ namespace { optional @skip(if: true) } }",
                data = mapOf("namespace" to mutableMapOf<String, Any?>()),
                expectedData = mapOf("namespace" to emptyMap<String, Any?>()),
            ),
            TestCase(
                name = "missing namespace is created when only its placeholder was selected",
                query = "{ namespace { optional @skip(if: true) } }",
                data = emptyMap(),
                expectedData = mapOf("namespace" to emptyMap<String, Any?>()),
            ),
            TestCase(
                name = "explicit null namespace is preserved when only its placeholder was selected",
                query = "{ namespace { optional @skip(if: true) } }",
                data = mapOf("namespace" to null),
                expectedData = mapOf("namespace" to null),
            ),
            TestCase(
                name = "client-selected typename is preserved",
                query = "{ namespace { __typename } }",
                data = mapOf("namespace" to mutableMapOf("__typename" to "Namespace")),
                expectedData = mapOf("namespace" to mapOf("__typename" to "Namespace")),
            ),
            TestCase(
                name = "client-selected aliased typename is preserved",
                query = "{ namespace { kind: __typename } }",
                data = mapOf("namespace" to mutableMapOf("kind" to "Namespace")),
                expectedData = mapOf("namespace" to mapOf("kind" to "Namespace")),
            ),
            TestCase(
                name = "missing legacy artificial typename still nulls the namespace",
                query = "{ namespace { __typename__skip_include____skip: __typename } }",
                data = mapOf("namespace" to mutableMapOf<String, Any?>()),
                expectedData = mapOf("namespace" to null),
            ),
            TestCase(
                name = "missing client-selected typename still nulls the namespace",
                query = "{ namespace { kind: __typename } }",
                data = mapOf("namespace" to mutableMapOf<String, Any?>()),
                expectedData = mapOf("namespace" to null),
            ),
            TestCase(
                name = "missing real non-null child still nulls the namespace",
                query = "{ namespace { required } }",
                data = mapOf("namespace" to mutableMapOf<String, Any?>()),
                expectedData = mapOf("namespace" to null),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `merges nested objects while preserving leaf replacement`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val existingData: JsonMap,
            val newData: JsonMap,
            val expected: JsonMap,
        )

        fun execute(testCase: TestCase) {
            // Given
            val schema = SchemaGenerator.createdMockedSchema(
                """
                    directive @namespaced on FIELD_DEFINITION

                    type Query {
                        namespace: Namespace @namespaced
                    }
                    type Namespace {
                        issue: Issue
                    }
                    type Issue {
                        id: ID
                        name: String
                        details: Details
                        tags: [String]
                    }
                    type Details {
                        key: String
                        name: String
                    }
                """.trimIndent(),
            )
            val operation = NadelOperationFactory(
                schema = schema,
                document = Parser.parse(
                    """
                        {
                            namespace {
                                issue {
                                    id
                                    name
                                    details {
                                        key
                                        name
                                    }
                                    tags
                                }
                            }
                        }
                    """.trimIndent(),
                ),
                operationName = null,
                maxFieldCount = Int.MAX_VALUE,
                maxDepthCount = Int.MAX_VALUE,
                deferSupport = true,
                cache = null,
                legacyDeferMerging = false,
            ).create().makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val results = listOf(testCase.existingData, testCase.newData).map { issue ->
                NadelServiceExecutionResultImpl(
                    data = mutableMapOf("namespace" to mutableMapOf("issue" to issue)),
                )
            }

            // When
            val result = NadelResultMerger.mergeResults(operation.topLevelFields, schema, results)

            // Then
            assertEquals(emptyList(), result.errors)
            assertSame(results.first().data["namespace"], result.getData<JsonMap>()["namespace"])
            assertEquals(
                mapOf("namespace" to mapOf("issue" to testCase.expected)),
                result.getData(),
            )
        }

        return listOf(
            TestCase(
                name = "disjoint issue properties are retained",
                existingData = mutableMapOf("id" to "issue-1"),
                newData = mapOf("name" to "Issue"),
                expected = mapOf("id" to "issue-1", "name" to "Issue"),
            ),
            TestCase(
                name = "overlapping nested objects are recursively merged",
                existingData = mutableMapOf("details" to mutableMapOf("key" to "PROJ")),
                newData = mapOf("details" to mapOf("name" to "Project")),
                expected = mapOf("details" to mapOf("key" to "PROJ", "name" to "Project")),
            ),
            TestCase(
                name = "lists on disjoint properties are retained",
                existingData = mutableMapOf("tags" to listOf("first")),
                newData = mapOf("name" to "Issue"),
                expected = mapOf("tags" to listOf("first"), "name" to "Issue"),
            ),
            TestCase(
                name = "incoming null still replaces an existing nested object",
                existingData = mutableMapOf("details" to mutableMapOf("key" to "PROJ")),
                newData = mapOf("details" to null),
                expected = mapOf("details" to null),
            ),
            TestCase(
                name = "incoming scalar still replaces an existing scalar",
                existingData = mutableMapOf("name" to "First"),
                newData = mapOf("name" to "Second"),
                expected = mapOf("name" to "Second"),
            ),
            TestCase(
                name = "incoming list still replaces an existing list",
                existingData = mutableMapOf("tags" to listOf("first", "second")),
                newData = mapOf("tags" to listOf("third")),
                expected = mapOf("tags" to listOf("third")),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }
}
