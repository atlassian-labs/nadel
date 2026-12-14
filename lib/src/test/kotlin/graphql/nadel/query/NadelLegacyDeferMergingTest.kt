package graphql.nadel.query

import graphql.GraphQLContext
import graphql.execution.RawVariables
import graphql.nadel.engine.util.JsonMap
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.ExecutableNormalizedOperationFactory
import graphql.parser.Parser
import graphql.schema.idl.SchemaGenerator
import graphql.validation.Validator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.assertEquals

@Deprecated("Legacy defer compatibility coverage")
class NadelLegacyDeferMergingTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
            type Query {
                me: User
                jira: Issue
                node: Node
            }
            interface Node {
                id: ID!
                name: String!
            }
            type User implements Node {
                id: ID!
                name: String!
                email: String!
                profile: Profile
            }
            type Team implements Node {
                id: ID!
                name: String!
            }
            type Profile {
                id: ID!
                name: String!
            }
            type Issue {
                id: ID!
            }
        """.trimIndent(),
    )

    @Test
    fun `disabled mode keeps eager and deferred fields separate`() {
        // Given
        val factory = NadelOperationFactory(
            schema = schema,
            document = Parser.parse("{ me { name } ... @defer(label: \"A\") { me { id } } }"),
            operationName = null,
            maxFieldCount = 100,
            maxDepthCount = 10,
            deferSupport = true,
            cache = null,
            legacyDeferMerging = false,
        )

        // When
        val operation = factory.create().makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // Then
        assertEquals(
            listOf(emptyList<String?>() to listOf("name"), listOf("A") to listOf("id")),
            operation.topLevelFields.map { field -> field.deferredExecutions.map { it.label } to field.children.map { it.fieldName } },
        )
    }

    @TestFactory
    fun `enabled mode matches legacy merging`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val variables: List<JsonMap>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val document = Parser.parse(testCase.query)
            assertEquals(emptyList(), Validator().validateDocument(schema, document, Locale.ROOT))
            val operation = NadelOperationFactory(
                schema = schema,
                document = document,
                operationName = null,
                maxFieldCount = 100,
                maxDepthCount = 10,
                deferSupport = true,
                cache = null,
                legacyDeferMerging = true,
            ).create()
            val options = ExecutableNormalizedOperationFactory.Options.defaultOptions().deferSupport(true)
            val expected = testCase.variables.map { variables ->
                ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables(
                    schema,
                    document,
                    null,
                    RawVariables.of(variables),
                    options,
                ).topLevelFields.map(::snapshot)
            }

            // When
            val actual = testCase.variables.map { variables ->
                operation.makeLegacyExecutable(variables, GraphQLContext.getDefault(), Locale.ROOT)
                    .topLevelFields.map(::snapshot)
            }

            // Then
            assertEquals(expected, actual)
        }

        val booleanValues = listOf(true, false, true)
        val combinations = listOf(true, false).flatMap { first ->
            listOf(true, false).map { second -> mapOf<String, Any?>("first" to first, "second" to second) }
        }
        return listOf(
            TestCase(
                name = "eager and deferred",
                query = "{ me { name } ... @defer(label: \"A\") { me { id } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "multiple groups",
                query = "{ ... @defer(label: \"A\") { me { id } } ... @defer(label: \"B\") { me { name } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "unlabelled groups",
                query = "{ ... @defer { me { id } } ... @defer { me { name } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "eager and multiple groups",
                query = "{ me { email } ... @defer(label: \"A\") { me { id } } ... @defer(label: \"B\") { me { name } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "disjoint fields",
                query = "{ ... @defer(label: \"A\") { me { id } } ... @defer(label: \"B\") { jira { id } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "different aliases",
                query = "{ ... @defer(label: \"A\") { first: me { id } } ... @defer(label: \"B\") { second: me { name } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "same alias",
                query = "{ person: me { name } ... @defer(label: \"A\") { person: me { id } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "nested fields",
                query = "{ me { profile { name } ... @defer(label: \"A\") { profile { id } } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "abstract return type",
                query = "{ node { name } ... @defer(label: \"A\") { node { id } } }",
                variables = listOf(emptyMap()),
            ),
            TestCase(
                name = "conditional deferred occurrence",
                query = """
                    query(${'$'}first: Boolean!, ${'$'}second: Boolean!) {
                        me { name }
                        ... @defer(label: "A") {
                            me @include(if: ${'$'}first) @skip(if: ${'$'}second) { id }
                        }
                    }
                """.trimIndent(),
                variables = combinations,
            ),
            TestCase(
                name = "conditional eager occurrence",
                query = """
                    query(${'$'}enabled: Boolean!) {
                        me @include(if: ${'$'}enabled) { name }
                        ... @defer(label: "A") { me { id } }
                    }
                """.trimIndent(),
                variables = booleanValues.map { mapOf("enabled" to it) },
            ),
            TestCase(
                name = "conditional fragment",
                query = """
                    query(${'$'}enabled: Boolean!) {
                        me { name }
                        ... @include(if: ${'$'}enabled) {
                            ... @defer(label: "A") { me { id } }
                        }
                    }
                """.trimIndent(),
                variables = booleanValues.map { mapOf("enabled" to it) },
            ),
            TestCase(
                name = "conditional group memberships",
                query = """
                    query(${'$'}first: Boolean!, ${'$'}second: Boolean!) {
                        me { email }
                        ... @defer(label: "A") { me @include(if: ${'$'}first) { id } }
                        ... @defer(label: "B") { me @include(if: ${'$'}second) { name } }
                    }
                """.trimIndent(),
                variables = combinations,
            ),
            TestCase(
                name = "conditional defer",
                query = """
                    query(${'$'}enabled: Boolean!) {
                        me { name }
                        ... @defer(if: ${'$'}enabled, label: "A") { me { id } }
                    }
                """.trimIndent(),
                variables = booleanValues.map { mapOf("enabled" to it) },
            ),
            TestCase(
                name = "nested conditional defer",
                query = """
                    query(${'$'}enabled: Boolean!) {
                        ... @defer(label: "A") {
                            me { name }
                            ... @defer(if: ${'$'}enabled, label: "B") { me { id } }
                        }
                    }
                """.trimIndent(),
                variables = booleanValues.map { mapOf("enabled" to it) },
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    private fun snapshot(field: ExecutableNormalizedField): FieldSnapshot {
        return FieldSnapshot(
            fieldName = field.fieldName,
            resultKey = field.resultKey,
            objectTypeNames = field.objectTypeNames.sorted(),
            labels = field.deferredExecutions.map { it.label }.sortedBy { it },
            children = field.children.map(::snapshot),
        )
    }

    private data class FieldSnapshot(
        val fieldName: String,
        val resultKey: String,
        val objectTypeNames: List<String>,
        val labels: List<String?>,
        val children: List<FieldSnapshot>,
    )
}
