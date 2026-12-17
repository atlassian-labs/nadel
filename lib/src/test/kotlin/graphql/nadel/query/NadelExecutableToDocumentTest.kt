package graphql.nadel.query

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import graphql.GraphQLContext
import graphql.execution.RawVariables
import graphql.language.AstPrinter
import graphql.language.Document
import graphql.language.OperationDefinition
import graphql.nadel.schema.NeverWiringFactory
import graphql.normalized.ExecutableNormalizedOperationFactory
import graphql.normalized.ExecutableNormalizedOperationToAstCompiler
import graphql.scalars.ExtendedScalars
import graphql.schema.GraphQLSchema
import graphql.schema.idl.RuntimeWiring
import graphql.schema.idl.SchemaGenerator
import graphql.schema.idl.SchemaParser
import graphql.validation.Validator
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.math.BigDecimal
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

class NadelExecutableToDocumentTest {
    private val jsonObjectMapper = jacksonObjectMapper()

    @TestFactory
    fun `singleton list coercion for literals variables and defaults`(): List<DynamicTest> {
        data class TestCase(
            val type: String,
            val literal: String,
            val variable: Any?,
            val expectedJson: String,
            val valueSource: String = "literal",
        ) {
            val name: String
                get() = "$valueSource $literal as $type"
        }

        fun execute(testCase: TestCase) {
            // Given
            val schemaSdl = """
                type Query { echo(value: ${testCase.type}): String }
                input Input { value: Int, values: [Int] }
                enum Status { ACTIVE }
            """.trimIndent()
            val query = when (testCase.valueSource) {
                "literal" -> "query ListCoercion { echo(value: ${testCase.literal}) }"
                "variable" -> "query ListCoercion(\$value: ${testCase.type}) { echo(value: \$value) }"
                "default" -> "query ListCoercion(\$value: ${testCase.type} = ${testCase.literal}) { echo(value: \$value) }"
                else -> error("Unexpected source: ${testCase.valueSource}")
            }
            val (schema, operation) = parseOperation(schemaSdl, query)
            assertNotNull(operation)
            val rawVariables = if (testCase.valueSource == "variable") {
                mapOf("value" to testCase.variable)
            } else {
                emptyMap()
            }

            val executable = operation.makeLegacyExecutable(rawVariables, GraphQLContext.getDefault(), Locale.ROOT)

            // Compute argument values using the GraphQL Java reference implementation.
            val referenceOperation = ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables(
                schema,
                parseDocument(query),
                "ListCoercion",
                RawVariables.of(rawVariables),
            )
            val referenceDocument = ExecutableNormalizedOperationToAstCompiler.compileToDocument(
                schema,
                OperationDefinition.Operation.QUERY,
                "ListCoercion",
                referenceOperation.topLevelFields,
            ) { _, _, _ -> false }.document

            val referenceField = (referenceDocument.definitions.single() as OperationDefinition)
                .selectionSet.selections.single() as graphql.language.Field
            val referenceArguments = graphql.execution.ValuesResolver.getArgumentValues(
                schema.queryType.getFieldDefinition("echo").arguments,
                referenceField.arguments,
                graphql.execution.CoercedVariables.emptyVariables(),
                graphql.GraphQLContext.getDefault(),
                Locale.getDefault(),
            )

            // When
            val (document, variables) = compileToDocument(
                schema,
                operation.operationName,
                executable.topLevelFields,
                operation.operationKind.astOperation,
            )

            // Then
            assertEquals("{\"v0\":${testCase.expectedJson}}", jsonObjectMapper.writeValueAsString(variables))
            assertEquals(
                jsonObjectMapper.writeValueAsString(referenceArguments["value"]),
                jsonObjectMapper.writeValueAsString(variables["v0"]),
            )
            validateQuery(schema, document)
        }

        val cases = listOf(
            TestCase(
                type = "[Int]",
                literal = "1",
                variable = 1,
                expectedJson = "[1]",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "1",
                variable = 1,
                expectedJson = "[[1]]",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "[1, 2]",
                variable = listOf(1, 2),
                expectedJson = "[[1],[2]]",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "[[1], 2]",
                variable = listOf(listOf(1), 2),
                expectedJson = "[[1],[2]]",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "[null, 1]",
                variable = listOf(null, 1),
                expectedJson = "[null,[1]]",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "null",
                variable = null,
                expectedJson = "null",
            ),
            TestCase(
                type = "[[Int]]",
                literal = "[]",
                variable = emptyList<Int>(),
                expectedJson = "[]",
            ),
            TestCase(
                type = "[[Int!]!]!",
                literal = "1",
                variable = 1,
                expectedJson = "[[1]]",
            ),
            TestCase(
                type = "[[Input]]",
                literal = "{value: 1}",
                variable = mapOf("value" to 1),
                expectedJson = "[[{\"value\":1}]]",
            ),
            TestCase(
                type = "[Input]",
                literal = "{values: 1}",
                variable = mapOf("values" to 1),
                expectedJson = "[{\"values\":[1]}]",
            ),
            TestCase(
                type = "[Status]",
                literal = "ACTIVE",
                variable = "ACTIVE",
                expectedJson = "[\"ACTIVE\"]",
            ),
        )

        return cases.flatMap { testCase ->
            listOf("literal", "variable", "default").map { valueSource ->
                testCase.copy(valueSource = valueSource)
            }
        }.map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `simple query with one field`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    hello: String
                }
            """.trimIndent(),
            query = """
                query Hello {
                    hello
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        // language=GraphQL
        val expected = """
            query Hello {
              hello
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `nested query with multiple levels`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                    name: String
                    profile: Profile
                }
                type Profile {
                    bio: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        id
                        name
                        profile {
                            bio
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                id
                name
                profile {
                  bio
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `query without operation name`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    hello: String
                }
            """.trimIndent(),
            query = """
                {
                    hello
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        {
          hello
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `query with multiple fields`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    hello: String
                    world: String
                    foo: String
                }
            """.trimIndent(),
            query = """
                query MultiField {
                    hello
                    world
                    foo
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query MultiField {
          hello
          world
          foo
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `mutation operation`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    hello: String
                }
                type Mutation {
                    updateUser(id: ID!, name: String): User
                }
                type User {
                    id: ID!
                    name: String
                }
            """.trimIndent(),
            query = """
                mutation UpdateUser {
                    updateUser(id: "123", name: "John") {
                        id
                        name
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        mutation UpdateUser(${'$'}v0: ID!, ${'$'}v1: String) {
          updateUser(id: ${'$'}v0, name: ${'$'}v1) {
            id
            name
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        assertTrue(jsonObjectMapper.writeValueAsString(variables) == """{"v0":"123","v1":"John"}""")
        validateQuery(schema, document)
    }

    @Test
    fun `deeply nested query with arguments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user(id: ID!): User
                }
                type User {
                    id: ID!
                    name: String
                    posts: [Post]
                }
                type Post {
                    title: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user(id: "123") {
                        id
                        name
                        posts {
                            title
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query GetUser(${'$'}v0: ID!) {
          user(id: ${'$'}v0) {
            id
            name
            posts {
              title
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        assertTrue(jsonObjectMapper.writeValueAsString(variables) == """{"v0":"123"}""")
        validateQuery(schema, document)
    }

    @Test
    fun `field with arguments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user(id: ID!): User
                }
                type User {
                    id: ID!
                    name: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user(id: "123") {
                        id
                        name
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser(${'$'}v0: ID!) {
              user(id: ${'$'}v0) {
                id
                name
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        assertTrue(jsonObjectMapper.writeValueAsString(variables) == """{"v0":"123"}""")
        validateQuery(schema, document)
    }

    @Test
    fun `eager and deferred fields share variables at the same typed path`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                type Query {
                    jira: Jira
                }
                type Jira {
                    issueByKey(key: String!, cloudId: ID!): Issue
                }
                type Issue {
                    key: String!
                    issueId: ID!
                }
            """.trimIndent(),
            query = """
                query Lookup(${'$'}key: String!, ${'$'}cloudId: ID!) {
                    jira {
                        issueByKey(key: ${'$'}key, cloudId: ${'$'}cloudId) {
                            key
                        }
                    }
                    ... @defer(label: "redux") {
                        jira {
                            issueByKey(key: ${'$'}key, cloudId: ${'$'}cloudId) {
                                issueId
                            }
                        }
                    }
                }
            """.trimIndent(),
        )
        assertNotNull(operation)
        val executable = operation.makeLegacyExecutable(
            mapOf("key" to "TEST-1", "cloudId" to "cloud-1"),
            GraphQLContext.getDefault(),
            Locale.ROOT,
        )

        // When
        val (document, variables) = compileToDocument(
            schema = schema,
            operationName = operation.operationName,
            fields = executable.topLevelFields,
            operationKind = executable.operation,
        )

        // Then
        val expected = """
            query Lookup(${'$'}v0: String!, ${'$'}v1: ID!) {
                jira {
                    issueByKey(key: ${'$'}v0, cloudId: ${'$'}v1) {
                        key
                    }
                }
                ... @defer(label: "redux") {
                    jira {
                        issueByKey(key: ${'$'}v0, cloudId: ${'$'}v1) {
                            issueId
                        }
                    }
                }
            }
        """.trimIndent()
        assertEquals(AstPrinter.printAst(parseDocument(expected)), AstPrinter.printAst(document))
        assertEquals(mapOf("v0" to "TEST-1", "v1" to "cloud-1"), variables)
        validateQuery(schema, document)
    }

    @Test
    fun `custom scalar decimal literals retain their precision`() {
        // Given
        val schema = SchemaGenerator().makeExecutableSchema(
            SchemaParser().parse(
                """
                    scalar BigDecimal
                    type Query { echo(value: BigDecimal): String }
                """.trimIndent(),
            ),
            RuntimeWiring.newRuntimeWiring()
                .scalar(ExtendedScalars.GraphQLBigDecimal)
                .build(),
        )
        val query = parseDocument("{ echo(value: 0.123456789012345678901234567890) }")
        validateQuery(schema, query)
        val operation = NadelOperationFactory(
            schema = schema,
            document = query,
            operationName = null,
            maxFieldCount = 1_000,
            maxDepthCount = 50,
            deferSupport = true,
            cache = null,
            legacyDeferMerging = false,
        ).create()
        val executable = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executable.topLevelFields,
            executable.operation,
        )

        // Then
        assertEquals(BigDecimal("0.123456789012345678901234567890"), variables.getValue("v0"))
        assertEquals(
            """{"v0":0.123456789012345678901234567890}""",
            jsonObjectMapper.writeValueAsString(variables),
        )
        validateQuery(schema, document)
    }

    @Test
    fun `field with alias`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                    name: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        userId: id
                        fullName: name
                        name
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                userId: id
                fullName: name
                name
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `named fragment on type`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                    name: String
                    email: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        ...UserFields
                    }
                }
                fragment UserFields on User {
                    id
                    name
                    email
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                id
                name
                email
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `inline fragment on interface`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    node: Node
                }
                interface Node {
                    id: ID!
                }
                type User implements Node {
                    id: ID!
                    name: String
                }
                type Post implements Node {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query GetNode {
                    node {
                        id
                        ... on User {
                            name
                        }
                        ... on Post {
                            title
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetNode {
              node {
                id
                ... on User {
                  name
                }
                ... on Post {
                  title
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @TestFactory
    fun `arguments use the selected field definition`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val selection: String,
            val expectedQuery: String,
            val expectedVariables: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (schema, operation) = parseOperation(
                schema = """
                    type Query {
                        item: Item
                    }

                    interface Item {
                        lookup(id: ID, prefix: String): String
                    }

                    type ConcreteItem implements Item {
                        lookup(prefix: String, id: ID, extra: Int): String
                    }
                """.trimIndent(),
                query = """
                    query Lookup {
                        item {
                            ${testCase.selection}
                        }
                    }
                """.trimIndent(),
            )
            assertNotNull(operation)
            val executable = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // When
            val (document, variables) = compileToDocument(
                schema,
                operation.operationName,
                executable.topLevelFields,
                executable.operation,
            )

            // Then
            assertEquals(AstPrinter.printAst(parseDocument(testCase.expectedQuery)), AstPrinter.printAst(document))
            assertEquals(testCase.expectedVariables, jsonObjectMapper.writeValueAsString(variables))
            validateQuery(schema, document)
        }

        return listOf(
            TestCase(
                name = "interface arguments stay bare and use the interface definition",
                selection = """
                    lookup(id: "1", prefix: "item-")
                """.trimIndent(),
                expectedQuery = """
                    query Lookup(${'$'}v0: ID, ${'$'}v1: String) {
                        item {
                            lookup(id: ${'$'}v0, prefix: ${'$'}v1)
                        }
                    }
                """.trimIndent(),
                expectedVariables = """{"v0":"1","v1":"item-"}""",
            ),
            TestCase(
                name = "implementation-only arguments retain their type fragment",
                selection = """
                    ... on ConcreteItem {
                        lookup(id: "1", extra: 7)
                    }
                """.trimIndent(),
                expectedQuery = """
                    query Lookup(${'$'}v0: ID, ${'$'}v1: Int) {
                        item {
                            ... on ConcreteItem {
                                lookup(id: ${'$'}v0, extra: ${'$'}v1)
                            }
                        }
                    }
                """.trimIndent(),
                expectedVariables = """{"v0":"1","v1":7}""",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `interface implementations have more specific field types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val inputQuery: String,
            val expectedQuery: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (schema, operation) = parseOperation(
                schema = """
                    type Query {
                        animal: Animal
                    }
                    interface Node {
                        id: ID
                    }
                    interface Animal implements Node {
                        id: ID!
                        friend: Node
                        name: String
                    }
                    type Dog implements Node & Animal {
                        id: ID!
                        name: String
                        paw: String
                        friend: Animal
                    }
                    type Cat implements Node & Animal {
                        id: ID!
                        name: String
                        meow: String
                        friend: Cat
                    }
                """.trimIndent(),
                query = testCase.inputQuery,
            )

            assertNotNull(operation)
            val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // When
            val (document, variables) = compileToDocument(
                schema,
                operation.operationName,
                executableOperation.topLevelFields,
                operation.operationKind.astOperation
            )

            // Then
            // language=GraphQL
            assertEquals(testCase.expectedQuery, AstPrinter.printAst(document).trim())
            assertTrue(variables.isEmpty())
            validateQuery(schema, document)
        }

        return listOf(
            TestCase(
                name = "separate Dog and Cat branches",
                inputQuery = """
                    query GetFriend {
                      animal {
                        ... on Dog {
                          friend { name }
                        }
                        ... on Cat {
                          friend { meow }
                        }
                      }
                    }
                """.trimIndent(),
                expectedQuery = """
                    query GetFriend {
                      animal {
                        ... on Dog {
                          friend {
                            name
                          }
                        }
                        ... on Cat {
                          friend {
                            meow
                          }
                        }
                      }
                    }
                """.trimIndent(),
            ),
            TestCase(
                name = "Cat branch",
                inputQuery = """
                    query GetFriend {
                      animal {
                        ... on Cat {
                          friend { meow }
                        }
                      }
                    }
                """.trimIndent(),
                expectedQuery = """
                    query GetFriend {
                      animal {
                        ... on Cat {
                          friend {
                            meow
                          }
                        }
                      }
                    }
                """.trimIndent(),
            ),
            TestCase(
                name = "nested Animal and Cat branches",
                inputQuery = """
                    query GetFriend {
                      animal {
                        friend {
                          ... on Animal { name }
                          ... on Cat { meow }
                        }
                      }
                    }
                """.trimIndent(),
                expectedQuery = """
                    query GetFriend {
                      animal {
                        friend {
                          ... on Cat {
                            name
                            meow
                          }
                          ... on Dog {
                            name
                          }
                        }
                      }
                    }
                """.trimIndent(),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `union with mixed inline and named fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post | Comment
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
                type Comment {
                    id: ID!
                    text: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        ...UserFields
                        ... on Post {
                            id
                            title
                        }
                        ... on Comment {
                            id
                            text
                        }
                    }
                }
                fragment UserFields on User {
                    id
                    name
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query Search {
          search {
            ... on User {
              id
              name
            }
            ... on Post {
              id
              title
            }
            ... on Comment {
              id
              text
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @TestFactory
    fun `compacted child fragments only select possible parent output types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val outputTypes: String,
            val firstInterfaces: String,
            val secondInterfaces: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (schema, operation) = parseOperation(
                schema = """
                    type Query { containers: Container }
                    union Container = One | Two
                    type One { items: FirstItems }
                    type Two { items: SecondItems }
                    ${testCase.outputTypes}
                    interface Item { id(limit: Int): ID }
                    type A implements ${testCase.firstInterfaces} {
                        id(limit: Int): ID
                        marker: ID
                    }
                    type B implements ${testCase.firstInterfaces} {
                        id(limit: Int): ID
                        marker: ID
                    }
                    type C implements ${testCase.secondInterfaces} {
                        id(limit: Int): ID
                        marker: ID
                    }
                    type D implements ${testCase.secondInterfaces} {
                        id(limit: Int): ID
                        marker: ID
                    }
                """.trimIndent(),
                query = """
                    query SelectItems {
                        containers {
                            ... on One {
                                items { ... on Item { id(limit: 7) } }
                            }
                            ... on Two {
                                items { ... on Item { id(limit: 7) } }
                            }
                        }
                    }
                """.trimIndent(),
            )
            assertNotNull(operation)
            val executable = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // When
            val (document, variables) = compileToDocument(
                schema,
                operation.operationName,
                executable.topLevelFields,
                executable.operation,
            )

            // Then
            val items = operation.topLevelFields.single().children.getValue("items").single()
            assertEquals(setOf("One", "Two"), items.objectTypeNames)
            assertEquals(setOf("A", "B", "C", "D"), items.children.getValue("id").single().objectTypeNames)
            val expected = """
                query SelectItems(${'$'}v0: Int, ${'$'}v1: Int, ${'$'}v2: Int, ${'$'}v3: Int) {
                    containers {
                        ... on One {
                            items {
                                ... on A { id(limit: ${'$'}v0) }
                                ... on B { id(limit: ${'$'}v1) }
                            }
                        }
                        ... on Two {
                            items {
                                ... on C { id(limit: ${'$'}v2) }
                                ... on D { id(limit: ${'$'}v3) }
                            }
                        }
                    }
                }
            """.trimIndent()
            assertEquals(AstPrinter.printAst(parseDocument(expected)), AstPrinter.printAst(document))
            assertEquals("""{"v0":7,"v1":7,"v2":7,"v3":7}""", jsonObjectMapper.writeValueAsString(variables))
            validateQuery(schema, document)
        }

        return listOf(
            TestCase(
                name = "union output types",
                outputTypes = """
                    union FirstItems = A | B
                    union SecondItems = C | D
                """.trimIndent(),
                firstInterfaces = "Item",
                secondInterfaces = "Item",
            ),
            TestCase(
                name = "interface output types",
                outputTypes = """
                    interface FirstItems { marker: ID }
                    interface SecondItems { marker: ID }
                """.trimIndent(),
                firstInterfaces = "Item & FirstItems",
                secondInterfaces = "Item & SecondItems",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `union with nested fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                    profile: Profile
                }
                type Post {
                    id: ID!
                    title: String
                }
                type Profile {
                    bio: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        ...UserDetails
                        ...PostFields
                    }
                }
                fragment UserDetails on User {
                    id
                    name
                    profile {
                        bio
                    }
                }
                fragment PostFields on Post {
                    id
                    title
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query Search {
          search {
            ... on User {
              id
              name
              profile {
                bio
              }
            }
            ... on Post {
              id
              title
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with overlapping fields from inline fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        ... on User {
                            id
                        }
                        ... on Post {
                            id
                        }
                        ... on User {
                            name
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query Search {
          search {
            ... on User {
              id
              name
            }
            ... on Post {
              id
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with only typename field and no type conditions`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        __typename
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query Search {
          search {
            __typename
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `large union with multiple types using fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    content: Content
                }
                union Content = Post | Comment | Image | Video
                type Post {
                    id: ID!
                    title: String
                }
                type Comment {
                    id: ID!
                    text: String
                }
                type Image {
                    id: ID!
                    url: String
                }
                type Video {
                    id: ID!
                    duration: Int
                }
            """.trimIndent(),
            query = """
                query GetContent {
                    content {
                        ... on Post {
                            id
                            title
                        }
                        ... on Comment {
                            id
                            text
                        }
                        ... on Image {
                            id
                            url
                        }
                        ... on Video {
                            id
                            duration
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            executableOperation.operation,
        )

        // Then
        val expected = """
        query GetContent {
          content {
            ... on Post {
              id
              title
            }
            ... on Comment {
              id
              text
            }
            ... on Image {
              id
              url
            }
            ... on Video {
              id
              duration
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `multiple fragments on same type`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                    name: String
                    email: String
                    phone: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        ...BaseFields
                        ...ContactFields
                    }
                }
                fragment BaseFields on User {
                    id
                    name
                }
                fragment ContactFields on User {
                    email
                    phone
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                id
                name
                email
                phone
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `prints same field with different aliases`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        userId: id
                        id
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                userId: id
                id
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with inline fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        ... on User {
                            id
                            name
                        }
                        ... on Post {
                            id
                            title
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query Search {
              search {
                ... on User {
                  id
                  name
                }
                ... on Post {
                  id
                  title
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with named fragments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        ...UserFields
                        ...PostFields
                    }
                }
                fragment UserFields on User {
                    id
                    name
                }
                fragment PostFields on Post {
                    id
                    title
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query Search {
              search {
                ... on User {
                  id
                  name
                }
                ... on Post {
                  id
                  title
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with typename field`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search: SearchResult
                }
                union SearchResult = User | Post
                type User {
                    id: ID!
                    name: String
                }
                type Post {
                    id: ID!
                    title: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search {
                        __typename
                        ... on User {
                            id
                            name
                        }
                        ... on Post {
                            id
                            title
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query Search {
              search {
                __typename
                ... on User {
                  id
                  name
                }
                ... on Post {
                  id
                  title
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `union with multiple types and nested fields`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    content: Content
                }
                union Content = Article | Video
                type Article {
                    id: ID!
                    title: String
                    author: Author
                }
                type Video {
                    id: ID!
                    duration: Int
                }
                type Author {
                    name: String
                }
            """.trimIndent(),
            query = """
                query GetContent {
                    content {
                        ... on Article {
                            id
                            title
                            author {
                                name
                            }
                        }
                        ... on Video {
                            id
                            duration
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetContent {
              content {
                ... on Article {
                  id
                  title
                  author {
                    name
                  }
                }
                ... on Video {
                  id
                  duration
                }
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `redundant type conditions on same field`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    user: User
                }
                type User {
                    id: ID!
                    name: String
                }
            """.trimIndent(),
            query = """
                query GetUser {
                    user {
                        id
                        ... on User {
                            name
                        }
                        ... on User {
                            name
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        // language=GraphQL
        val expected = """
            query GetUser {
              user {
                id
                name
              }
            }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `select generic interface and concrete implementation`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    node: Node
                }
                interface Node {
                    id: ID!
                }
                interface Animal implements Node {
                    id: ID!
                    name: String
                }
                type Dog implements Animal & Node {
                    id: ID!
                    name: String
                    breed: String
                }
            """.trimIndent(),
            query = """
                query GetNode {
                    node {
                        id
                        ... on Animal {
                            name
                        }
                        ... on Dog {
                            breed
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation
        )

        // Then
        val expected = """
        query GetNode {
          node {
            id
            ... on Dog {
              name
              breed
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isEmpty())
        validateQuery(schema, document)
    }

    @Test
    fun `input object as argument`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    createUser(input: UserInput!): User
                }
                input UserInput {
                    name: String!
                    email: String!
                }
                type User {
                    id: ID!
                    name: String
                    email: String
                }
            """.trimIndent(),
            query = """
                mutation CreateUser {
                    createUser(input: { name: "John", email: "john@example.com" }) {
                        id
                        name
                        email
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation CreateUser(${'$'}v0: UserInput!) {
          createUser(input: ${'$'}v0) {
            id
            name
            email
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"name":"John","email":"john@example.com"}}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `nested input objects as argument`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    createPost(input: CreatePostInput!): Post
                }
                input CreatePostInput {
                    title: String!
                    content: String!
                    author: AuthorInput!
                }
                input AuthorInput {
                    name: String!
                    bio: String
                }
                type Post {
                    id: ID!
                    title: String
                    author: Author
                }
                type Author {
                    name: String
                    bio: String
                }
            """.trimIndent(),
            query = """
                mutation CreatePost {
                    createPost(input: { title: "Hello", content: "World", author: { name: "Alice", bio: "Developer" } }) {
                        id
                        title
                        author {
                            name
                            bio
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation CreatePost(${'$'}v0: CreatePostInput!) {
          createPost(input: ${'$'}v0) {
            id
            title
            author {
              name
              bio
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"title":"Hello","content":"World","author":{"name":"Alice","bio":"Developer"}}}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `arguments on nested fields with mixed scalar types`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    users(limit: Int, offset: Int): [User]
                }
                type User {
                    id: ID!
                    name: String
                    posts(limit: Int, sort: String): [Post]
                }
                type Post {
                    id: ID!
                    title: String
                    rating: Float
                }
            """.trimIndent(),
            query = """
                query GetUsers {
                    users(limit: 10, offset: 5) {
                        id
                        name
                        posts(limit: 3, sort: "date") {
                            id
                            title
                            rating
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query GetUsers(${'$'}v0: Int, ${'$'}v1: String, ${'$'}v2: Int, ${'$'}v3: Int) {
          users(limit: ${'$'}v2, offset: ${'$'}v3) {
            id
            name
            posts(limit: ${'$'}v0, sort: ${'$'}v1) {
              id
              title
              rating
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":3,"v1":"date","v2":10,"v3":5}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `input object with array of scalars`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    searchUsers(filter: SearchFilter!): [User]
                }
                input SearchFilter {
                    tags: [String!]!
                    ids: [ID!]
                    scores: [Float!]
                }
                type User {
                    id: ID!
                    name: String
                }
            """.trimIndent(),
            query = """
                query SearchUsers {
                    searchUsers(filter: { tags: ["admin", "active"], ids: ["1", "2", "3"], scores: [8.5, 9.2] }) {
                        id
                        name
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query SearchUsers(${'$'}v0: SearchFilter!) {
          searchUsers(filter: ${'$'}v0) {
            id
            name
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"tags":["admin","active"],"ids":["1","2","3"],"scores":[8.5,9.2]}}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `multiple input arguments with different scalar types`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    search(text: String!, limit: Int!, offset: Int!, active: Boolean!): [Result]
                }
                type Result {
                    id: ID!
                    content: String
                }
            """.trimIndent(),
            query = """
                query Search {
                    search(text: "test", limit: 20, offset: 0, active: true) {
                        id
                        content
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query Search(${'$'}v0: String!, ${'$'}v1: Int!, ${'$'}v2: Int!, ${'$'}v3: Boolean!) {
          search(text: ${'$'}v0, limit: ${'$'}v1, offset: ${'$'}v2, active: ${'$'}v3) {
            id
            content
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":"test","v1":20,"v2":0,"v3":true}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `deeply nested input objects with mixed types`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    complexMutation(input: ComplexInput!): Result
                }
                input ComplexInput {
                    metadata: MetadataInput!
                    tags: [String!]!
                    priority: Int
                    enabled: Boolean!
                }
                input MetadataInput {
                    key: String!
                    value: String!
                    nested: NestedMetadata
                }
                input NestedMetadata {
                    field1: String
                    field2: Int
                }
                type Result {
                    success: Boolean
                    message: String
                }
            """.trimIndent(),
            query = """
                mutation ComplexMutation {
                    complexMutation(input: {
                        metadata: {
                            key: "version",
                            value: "1.0",
                            nested: { field1: "test", field2: 42 }
                        },
                        tags: ["tag1", "tag2"],
                        priority: 5,
                        enabled: true
                    }) {
                        success
                        message
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation ComplexMutation(${'$'}v0: ComplexInput!) {
          complexMutation(input: ${'$'}v0) {
            success
            message
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals(
            """{"v0":{"metadata":{"key":"version","value":"1.0","nested":{"field1":"test","field2":42}},"tags":["tag1","tag2"],"priority":5,"enabled":true}}""",
            variablesJson
        )
        validateQuery(schema, document)
    }

    @Test
    fun `input object with null values and optional fields`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                  echo: String
                }
                type Mutation {
                    updateUser(input: UpdateUserInput!): User
                }
                input UpdateUserInput {
                    id: ID!
                    name: String
                    email: String
                    age: Int
                }
                type User {
                    id: ID!
                    name: String
                    email: String
                    age: Int
                }
            """.trimIndent(),
            query = """
                mutation UpdateUser {
                    updateUser(input: { id: "123", name: "Updated", email: null, age: 30 }) {
                        id
                        name
                        email
                        age
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation UpdateUser(${'$'}v0: UpdateUserInput!) {
          updateUser(input: ${'$'}v0) {
            id
            name
            email
            age
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"id":"123","name":"Updated","email":null,"age":30}}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `multiple mutations with input objects and nested arguments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    createComment(postId: ID!, input: CommentInput!): Comment
                }
                input CommentInput {
                    text: String!
                    author: AuthorInput!
                }
                input AuthorInput {
                    name: String!
                    email: String
                }
                type Comment {
                    id: ID!
                    text: String
                    author: Author
                }
                type Author {
                    name: String
                    email: String
                }
            """.trimIndent(),
            query = """
                mutation CreateComment {
                    createComment(postId: "post123", input: { text: "Great post!", author: { name: "Bob", email: "bob@example.com" } }) {
                        id
                        text
                        author {
                            name
                            email
                        }
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation CreateComment(${'$'}v0: ID!, ${'$'}v1: CommentInput!) {
          createComment(postId: ${'$'}v0, input: ${'$'}v1) {
            id
            text
            author {
              name
              email
            }
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":"post123","v1":{"text":"Great post!","author":{"name":"Bob","email":"bob@example.com"}}}""", variablesJson)
        validateQuery(schema, document)
    }

    @TestFactory
    fun `test skip include`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val skip: Boolean,
            val include: Boolean,
            val expected: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (schema, operation) = parseOperation(
                schema = """
                    type Query {
                        user: User
                    }
                    type User {
                        id: ID!
                        name: String
                    }
                """.trimIndent(),
                query = """
                    query GetUser(${'$'}skip: Boolean!, ${'$'}include: Boolean!) {
                        user {
                            id @skip(if: ${'$'}skip)
                            name @include(if: ${'$'}include)
                        }
                    }
                """.trimIndent(),
            )

            assertNotNull(operation)
            val executableOperation = operation.makeLegacyExecutable(variables = mapOf(
                    "skip" to testCase.skip,
                    "include" to testCase.include,
                ), GraphQLContext.getDefault(), Locale.ROOT)

            // When
            val (document, variables) = compileToDocument(
                schema,
                operation.operationName,
                executableOperation.topLevelFields,
                operation.operationKind.astOperation
            )

            // Then
            assertEquals(testCase.expected, AstPrinter.printAst(document).trim())
            assertTrue(variables.isEmpty())
            validateQuery(schema, document)
        }

        return listOf(
            TestCase(
                name = "skip id and include name",
                skip = true,
                include = true,
                expected = """
                    query GetUser {
                      user {
                        name
                      }
                    }
                """.trimIndent(),
            ),
            TestCase(
                name = "skip both fields",
                skip = true,
                include = false,
                expected = """
                    query GetUser {
                      user {
                        __nadel_placeholder: __typename
                      }
                    }
                """.trimIndent(),
            ),
            TestCase(
                name = "include both fields",
                skip = false,
                include = true,
                expected = """
                    query GetUser {
                      user {
                        id
                        name
                      }
                    }
                """.trimIndent(),
            ),
            TestCase(
                name = "include id and exclude name",
                skip = false,
                include = false,
                expected = """
                    query GetUser {
                      user {
                        id
                      }
                    }
                """.trimIndent(),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `enum value as argument`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    users(status: UserStatus!): [User]
                }
                enum UserStatus {
                    ACTIVE
                    INACTIVE
                    PENDING
                }
                type User {
                    id: ID!
                    name: String
                    status: UserStatus!
                }
            """.trimIndent(),
            query = """
                query GetUsers {
                    users(status: ACTIVE) {
                        id
                        name
                        status
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query GetUsers(${'$'}v0: UserStatus!) {
          users(status: ${'$'}v0) {
            id
            name
            status
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":"ACTIVE"}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `multiple enum values as arguments`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    filterUsers(status: UserStatus!, role: UserRole!): [User]
                }
                enum UserStatus {
                    ACTIVE
                    INACTIVE
                }
                enum UserRole {
                    ADMIN
                    USER
                    GUEST
                }
                type User {
                    id: ID!
                    name: String
                    status: UserStatus!
                    role: UserRole!
                }
            """.trimIndent(),
            query = """
                query FilterUsers {
                    filterUsers(status: ACTIVE, role: ADMIN) {
                        id
                        name
                        status
                        role
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query FilterUsers(${'$'}v0: UserStatus!, ${'$'}v1: UserRole!) {
          filterUsers(status: ${'$'}v0, role: ${'$'}v1) {
            id
            name
            status
            role
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":"ACTIVE","v1":"ADMIN"}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `enum in input object`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    createUser(input: CreateUserInput!): User
                }
                input CreateUserInput {
                    name: String!
                    status: UserStatus!
                    role: UserRole!
                }
                enum UserStatus {
                    ACTIVE
                    INACTIVE
                }
                enum UserRole {
                    ADMIN
                    USER
                }
                type User {
                    id: ID!
                    name: String
                    status: UserStatus!
                    role: UserRole!
                }
            """.trimIndent(),
            query = """
                mutation CreateUser {
                    createUser(input: { name: "John", status: ACTIVE, role: ADMIN }) {
                        id
                        name
                        status
                        role
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation CreateUser(${'$'}v0: CreateUserInput!) {
          createUser(input: ${'$'}v0) {
            id
            name
            status
            role
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"name":"John","status":"ACTIVE","role":"ADMIN"}}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `enum array as argument`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    users(statuses: [UserStatus!]!): [User]
                }
                enum UserStatus {
                    ACTIVE
                    INACTIVE
                    PENDING
                }
                type User {
                    id: ID!
                    name: String
                    status: UserStatus!
                }
            """.trimIndent(),
            query = """
                query GetUsers {
                    users(statuses: [ACTIVE, PENDING]) {
                        id
                        name
                        status
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        query GetUsers(${'$'}v0: [UserStatus!]!) {
          users(statuses: ${'$'}v0) {
            id
            name
            status
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":["ACTIVE","PENDING"]}""", variablesJson)
        validateQuery(schema, document)
    }

    @Test
    fun `enum with all standard scalar types together`() {
        // Given
        val (schema, operation) = parseOperation(
            schema = """
                type Query {
                    echo: String
                }
                type Mutation {
                    complexQuery(input: ComplexInput!): Result
                }
                input ComplexInput {
                    text: String!
                    count: Int!
                    rating: Float!
                    isActive: Boolean!
                    id: ID!
                    status: Status!
                }
                enum Status {
                    DRAFT
                    PUBLISHED
                    ARCHIVED
                }
                type Result {
                    success: Boolean
                    message: String
                }
            """.trimIndent(),
            query = """
                mutation ComplexQuery {
                    complexQuery(input: {
                        text: "test",
                        count: 42,
                        rating: 4.5,
                        isActive: true,
                        id: "123",
                        status: PUBLISHED
                    }) {
                        success
                        message
                    }
                }
            """.trimIndent(),
        )

        assertNotNull(operation)
        val executableOperation = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

        // When
        val (document, variables) = compileToDocument(
            schema,
            operation.operationName,
            executableOperation.topLevelFields,
            operation.operationKind.astOperation,
        )

        // Then
        val expected = """
        mutation ComplexQuery(${'$'}v0: ComplexInput!) {
          complexQuery(input: ${'$'}v0) {
            success
            message
          }
        }
        """.trimIndent()
        assertEquals(expected, AstPrinter.printAst(document).trim())
        assertTrue(variables.isNotEmpty())
        val variablesJson = jsonObjectMapper.writeValueAsString(variables)
        assertEquals("""{"v0":{"text":"test","count":42,"rating":4.5,"isActive":true,"id":"123","status":"PUBLISHED"}}""", variablesJson)
        validateQuery(schema, document)
    }
}

private fun parseOperation(
    @Language("GraphQL")
    schema: String,
    @Language("GraphQL")
    query: String,
    operationName: String? = null,
): Pair<GraphQLSchema, NadelOperation?> {
    val graphQLSchema = buildSchema(schema)
    val document = parseDocument(query)

    val validationErrors = Validator().validateDocument(graphQLSchema, document, Locale.getDefault()).map { it.message }
    assertTrue(validationErrors.isEmpty())

    val factory = NadelOperationFactory(
        schema = graphQLSchema,
        document = document,
        operationName = operationName,
        maxFieldCount = 1_000,
        maxDepthCount = 50,
        deferSupport = true,
        cache = null,
        legacyDeferMerging = false,
    )

    return graphQLSchema to factory.create()
}

private fun buildSchema(sdl: String): GraphQLSchema {
    val typeDefinitionRegistry = SchemaParser().parse(sdl)

    return SchemaGenerator().makeExecutableSchema(
        typeDefinitionRegistry,
        RuntimeWiring.newRuntimeWiring()
            .wiringFactory(NeverWiringFactory())
            .build()
    )
}

private fun parseDocument(query: String): Document {
    return graphql.parser.Parser().parseDocument(query)
}

private fun validateQuery(schema: GraphQLSchema, document: Document) {
    val result = Validator().validateDocument(schema, document, Locale.getDefault())
    if (result.isEmpty()) {
        return
    }

    val message = result.joinToString(separator = "\n") { it.message }
    fail(message)
}
