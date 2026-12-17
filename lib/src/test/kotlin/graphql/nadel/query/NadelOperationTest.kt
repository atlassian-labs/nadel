package graphql.nadel.query

import graphql.GraphQLContext
import graphql.execution.CoercedVariables
import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.execution.RawVariables
import graphql.execution.ValuesResolver
import graphql.language.Argument
import graphql.language.AstPrinter
import graphql.language.Directive
import graphql.language.Document
import graphql.language.Field
import graphql.language.OperationDefinition
import graphql.language.OperationDefinition.Operation
import graphql.language.StringValue
import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.NadelOperationKind
import graphql.nadel.engine.util.getField
import graphql.nadel.query.argument.NadelArgument
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.ExecutableNormalizedOperation
import graphql.normalized.ExecutableNormalizedOperationFactory
import graphql.normalized.ExecutableNormalizedOperationToAstCompiler
import graphql.normalized.NormalizedInputValue
import graphql.parser.Parser
import graphql.schema.Coercing
import graphql.schema.GraphQLScalarType
import graphql.schema.GraphQLSchema
import graphql.schema.idl.RuntimeWiring
import graphql.schema.idl.SchemaGenerator
import graphql.schema.idl.SchemaParser
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.util.IdentityHashMap
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class NadelOperationTest {
    @Nested
    inner class Materialization {
        private val schema = SchemaGenerator.createdMockedSchema(
            """
                directive @tag(value: String! = "schema") repeatable on FIELD | QUERY
                directive @operationTimeout(ms: Int! = 100) on QUERY
                type Query { left: Node, echo: String }
                type Mutation { change: String }
                type Subscription { changed: String }
                interface Node { id: ID, config: Config }
                type A implements Node { id: ID, config: Config }
                type B implements Node { id: ID, config: Config }
                type Config { name: String }
            """.trimIndent(),
        )

        @Test
        fun `materialization returns a Java operation with accurate tree metadata and empty unused indexes`() {
            // Given
            setQuery(schema, "query Request { left { id config { name } } echo }")
            val config = field(
                "A", "config", 2,
                objectTypeNames = linkedSetOf("A", "B"),
                children = listOf(field("Config", "name", 3)),
            )
            val left = field(
                "Query", "left", 1,
                children = listOf(field("A", "id", 2, objectTypeNames = linkedSetOf("A", "B")), config),
            )
            val template = operation(listOf(left, field("Query", "echo", 1)))

            // When
            val executable = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // Then
            assertIs<ExecutableNormalizedOperation>(executable)
            assertEquals(Operation.QUERY, executable.operation)
            assertEquals("Request", executable.operationName)
            assertEquals(5, executable.operationFieldCount)
            assertEquals(3, executable.operationDepth)
            assertEquals(0, executable.fieldToNormalizedField.size())
            assertEquals(0, executable.normalizedFieldToMergedField.size)
            assertEquals(0, executable.coordinatesToNormalizedFields.size())
            assertEquals(0, executable.normalizedFieldToQueryDirectives.size)
            assertEquals(0, executable.operationDirectives.size)
        }

        @TestFactory
        fun `anonymous operations retain their operation kinds`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val query: String,
                val expected: Operation,
            )

            fun execute(testCase: TestCase) {
                // Given
                val template = parse(testCase.query)

                // When
                val operation = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

                // Then
                assertEquals(testCase.expected, operation.operation)
                assertEquals(null, operation.operationName)
                assertEquals(1, operation.operationFieldCount)
                assertEquals(1, operation.operationDepth)
            }

            return listOf(
                TestCase(
                    name = "query",
                    query = "{ echo }",
                    expected = Operation.QUERY,
                ),
                TestCase(
                    name = "mutation",
                    query = "mutation { change }",
                    expected = Operation.MUTATION,
                ),
                TestCase(
                    name = "subscription",
                    query = "subscription { changed }",
                    expected = Operation.SUBSCRIPTION,
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `an empty executable tree still resolves operation directives`() {
            // Given
            val template = parse(
                """
                    query Request(${'$'}take: Boolean!, ${'$'}timeout: Int! = 200) @operationTimeout(ms: ${'$'}timeout) {
                        echo @include(if: ${'$'}take)
                    }
                """.trimIndent(),
            )

            // When
            val executable = template.makeLegacyExecutable(mapOf("take" to false, "timeout" to 700), GraphQLContext.getDefault(), Locale.ROOT)

            // Then
            assertEquals(emptyList(), executable.topLevelFields)
            assertEquals(0, executable.operationFieldCount)
            assertEquals(0, executable.operationDepth)
            assertEquals(700, executable.operationDirectives.getValue("operationTimeout").single().getArgument("ms")!!.getValue<Int>())
        }

        @TestFactory
        fun `tree metadata includes prebuilt and runtime placeholders`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val prebuiltPlaceholder: Boolean,
            )

            fun execute(testCase: TestCase) {
                // Given
                val template = if (testCase.prebuiltPlaceholder) {
                    setQuery(schema, "{ left { __typename } }")
                    val placeholder = NadelField.makeTypeNameField(schema, linkedSetOf("A", "B"), NadelField.placeholderTypenameField, 2)
                    operation(listOf(rootField(children = listOf(placeholder))))
                } else {
                    setQuery(schema, "query(\$skip: Boolean!) { left { id @skip(if: \$skip) } }")
                    val id = field(
                        "A", "id", 2,
                        objectTypeNames = linkedSetOf("A", "B"),
                        include = condition("skip", truthy = false),
                    )
                    operation(listOf(rootField(children = listOf(id))))
                }

                // When
                val operation = template.makeLegacyExecutable(mapOf("skip" to true), GraphQLContext.getDefault(), Locale.ROOT)

                // Then
                val parent = operation.topLevelFields.single()
                val placeholder = parent.children.single()
                assertEquals(NadelField.placeholderTypenameField, placeholder.resultKey)
                assertSame(parent, placeholder.parent)
                assertEquals(2, operation.operationFieldCount)
                assertEquals(2, operation.operationDepth)
                assertEquals(0, operation.normalizedFieldToQueryDirectives.size)
            }

            return listOf(
                TestCase(
                    name = "prebuilt placeholder",
                    prebuiltPlaceholder = true,
                ),
                TestCase(
                    name = "runtime placeholder",
                    prebuiltPlaceholder = false,
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        @Suppress("DEPRECATION")
        fun `Java directive resolution handles variables and defaults without mutating the cache`() {
            // Given
            val query = """
                query Request(${'$'}label: String = "default", ${'$'}timeout: Int = 200) @operationTimeout(ms: ${'$'}timeout) {
                    echo @tag(value: ${'$'}label) @tag
                }
            """.trimIndent()
            val template = parse(query)
            val variables = mapOf("label" to "supplied", "timeout" to 300)

            // When
            val defaults = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val supplied = template.makeLegacyExecutable(variables, GraphQLContext.getDefault(), Locale.ROOT)
            val reference = ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables(
                schema,
                Parser().parseDocument(query),
                "Request",
                RawVariables.of(variables),
            )
            val repeatedDefaults = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // Then
            assertEquals(listOf("default", "schema"), tags(defaults))
            assertEquals(listOf("supplied", "schema"), tags(supplied))
            assertEquals(tags(reference), tags(supplied))
            assertEquals(listOf("default", "schema"), tags(repeatedDefaults))
            assertEquals(200, defaults.operationDirectives.getValue("operationTimeout").single().getArgument("ms")!!.getValue<Int>())
            assertEquals(300, supplied.operationDirectives.getValue("operationTimeout").single().getArgument("ms")!!.getValue<Int>())
        }

        @Test
        fun `directive coercion uses the supplied context and locale`() {
            // Given
            val context = GraphQLContext.newContext().of("prefix", "context").build()
            val token = GraphQLScalarType.newScalar()
                .name("Token")
                .coercing(object : Coercing<String, String> {
                    override fun parseValue(input: Any, graphQLContext: GraphQLContext, locale: Locale): String {
                        assertSame(context, graphQLContext)
                        assertEquals(Locale.JAPAN, locale)
                        return "$input:${graphQLContext.get<String>("prefix")}:${locale.language}"
                    }
                })
                .build()
            val customSchema = SchemaGenerator().makeExecutableSchema(
                SchemaParser().parse("scalar Token\ndirective @tag(value: Token!) on FIELD\ntype Query { echo: String }"),
                RuntimeWiring.newRuntimeWiring().scalar(token).build(),
            )
            val template = parse("query(${'$'}token: Token!) { echo @tag(value: ${'$'}token) }", customSchema)

            // When
            val executable = template.makeLegacyExecutable(mapOf("token" to "value"), context, Locale.JAPAN)

            // Then
            assertEquals(listOf("value:context:ja"), tags(executable))
        }

        @TestFactory
        fun `required input field validation matches GraphQL Java`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val input: Map<String, Any?>,
            )

            fun execute(testCase: TestCase) {
                // Given
                val schema = SchemaGenerator.createdMockedSchema(
                    "input ExampleInput { required: String! } type Query { echo(input: ExampleInput!): String }",
                )
                val query = "query Input(\$input: ExampleInput!) { echo(input: \$input) }"
                val template = parse(query, schema)
                val variables = mapOf("input" to testCase.input)
                val context = GraphQLContext.getDefault()
                val options = ExecutableNormalizedOperationFactory.Options.defaultOptions()
                    .graphQLContext(context)
                    .locale(Locale.ROOT)

                // When
                val expected = assertFailsWith<NonNullableValueCoercedAsNullException> {
                    ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables(
                        schema,
                        Parser().parseDocument(query),
                        "Input",
                        RawVariables.of(variables),
                        options,
                    )
                }
                val actual = assertFailsWith<NonNullableValueCoercedAsNullException> {
                    template.makeLegacyExecutable(variables, context, Locale.ROOT)
                }

                // Then
                assertEquals(expected.toSpecification(), actual.toSpecification())
            }

            return listOf(
                TestCase(
                    name = "missing",
                    input = emptyMap(),
                ),
                TestCase(
                    name = "null",
                    input = mapOf("required" to null),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `required variables are validated before fields are excluded`() {
            // Given
            val template = parse("query(${'$'}take: Boolean!, ${'$'}required: String!) { echo @include(if: ${'$'}take) @tag(value: ${'$'}required) }")

            // When
            val result = runCatching { template.makeLegacyExecutable(mapOf("take" to false), GraphQLContext.getDefault(), Locale.ROOT) }

            // Then
            assertIs<NonNullableValueCoercedAsNullException>(result.exceptionOrNull())
        }


        private fun parse(query: String, schema: GraphQLSchema = this.schema): NadelOperation {
            setQuery(schema, query)
            val selection = definition.selectionSet.getSelectionsOfType(Field::class.java).single()
            val field = rootField(include = getIncludeDependsOn(variableDefinitions, selection))
            directives(field, selection.directives)
            return operation(listOf(field))
        }

        private fun tags(operation: ExecutableNormalizedOperation): List<String> {
            return assertNotNull(operation.getQueryDirectives(operation.topLevelFields.single()))
                .getImmediateAppliedDirective("tag")
                .map { assertNotNull(assertNotNull(it.getArgument("value")).getValue<String>()) }
        }
    }

    @Nested
    inner class SchemaDefaults {
        private val schema = SchemaGenerator.createdMockedSchema(
            """
                type Query {
                    echo(limit: Int = 10, required: Int! = 20, input: Input = {value: 9}, inputs: [Input]): String
                }
                input Input {
                    value: Int = 30
                    required: Int! = 40
                    nested: Nested
                }
                input Nested { value: Int = 50 }
            """.trimIndent(),
        )

        @TestFactory
        fun `normalized defaults match GraphQL Java`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val query: String,
                val variables: Map<String, Any?> = emptyMap(),
            )

            fun execute(testCase: TestCase) {
                // Given
                val document = Parser.parse(testCase.query)
                setQuery(schema, testCase.query)
                val template = operation(listOf(rootField()))
                val reference = ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables(
                    schema,
                    document,
                    null,
                    RawVariables.of(testCase.variables),
                )

                // When
                val executable = template.makeLegacyExecutable(testCase.variables, GraphQLContext.getDefault(), Locale.ROOT)

                // Then
                assertEquals(
                    AstPrinter.printAst(compile(reference.topLevelFields)),
                    AstPrinter.printAst(compile(executable.topLevelFields)),
                )
            }

            return listOf(
                TestCase(
                    name = "omitted arguments",
                    query = "{ echo }",
                ),
                TestCase(
                    name = "missing argument variable",
                    query = "query(\$value: Int) { echo(limit: \$value) }",
                ),
                TestCase(
                    name = "provided argument variable",
                    query = "query(\$value: Int) { echo(limit: \$value) }",
                    variables = mapOf("value" to 7),
                ),
                TestCase(
                    name = "explicit null argument",
                    query = "query(\$value: Int) { echo(limit: \$value) }",
                    variables = mapOf("value" to null),
                ),
                TestCase(
                    name = "variable default",
                    query = "query(\$value: Int = 8) { echo(limit: \$value) }",
                ),
                TestCase(
                    name = "override variable default",
                    query = "query(\$value: Int = 8) { echo(limit: \$value) }",
                    variables = mapOf("value" to 7),
                ),
                TestCase(
                    name = "null overrides variable default",
                    query = "query(\$value: Int = 8) { echo(limit: \$value) }",
                    variables = mapOf("value" to null),
                ),
                TestCase(
                    name = "null variable default",
                    query = "query(\$value: Int = null) { echo(limit: \$value) }",
                ),
                TestCase(
                    name = "missing non-null argument with schema default",
                    query = "query(\$value: Int) { echo(required: \$value) }",
                ),
                TestCase(
                    name = "provided non-null argument",
                    query = "query(\$value: Int) { echo(required: \$value) }",
                    variables = mapOf("value" to 7),
                ),
                TestCase(
                    name = "explicit schema default argument",
                    query = "{ echo(limit: 10) }",
                ),
                TestCase(
                    name = "empty object literal",
                    query = "{ echo(input: {}) }",
                ),
                TestCase(
                    name = "provided object field",
                    query = "{ echo(input: {value: 3}) }",
                ),
                TestCase(
                    name = "explicit schema default object fields",
                    query = "{ echo(input: {value: 30, required: 40}) }",
                ),
                TestCase(
                    name = "missing object field variable",
                    query = "query(\$value: Int) { echo(input: {value: \$value}) }",
                ),
                TestCase(
                    name = "missing non-null object field with schema default",
                    query = "query(\$value: Int) { echo(input: {required: \$value}) }",
                ),
                TestCase(
                    name = "object field variable default",
                    query = "query(\$value: Int = 6) { echo(input: {value: \$value}) }",
                ),
                TestCase(
                    name = "explicit null object field",
                    query = "query(\$value: Int) { echo(input: {value: \$value}) }",
                    variables = mapOf("value" to null),
                ),
                TestCase(
                    name = "nested empty literal",
                    query = "{ echo(input: {nested: {}}) }",
                ),
                TestCase(
                    name = "missing input variable",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                ),
                TestCase(
                    name = "empty object variable",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                    variables = mapOf("input" to emptyMap<String, Any?>()),
                ),
                TestCase(
                    name = "provided object variable field",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                    variables = mapOf("input" to mapOf("value" to 3)),
                ),
                TestCase(
                    name = "null object variable field",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                    variables = mapOf("input" to mapOf("value" to null)),
                ),
                TestCase(
                    name = "nested empty object variable",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                    variables = mapOf("input" to mapOf("nested" to emptyMap<String, Any?>())),
                ),
                TestCase(
                    name = "null object variable",
                    query = "query(\$input: Input) { echo(input: \$input) }",
                    variables = mapOf("input" to null),
                ),
                TestCase(
                    name = "empty object variable default",
                    query = "query(\$input: Input = {}) { echo(input: \$input) }",
                ),
                TestCase(
                    name = "object variable default",
                    query = "query(\$input: Input = {value: 3, nested: {}}) { echo(input: \$input) }",
                ),
                TestCase(
                    name = "object list literal",
                    query = "{ echo(inputs: [{}, {value: 3, nested: {}}]) }",
                ),
                TestCase(
                    name = "object list variable",
                    query = "query(\$inputs: [Input]) { echo(inputs: \$inputs) }",
                    variables = mapOf("inputs" to listOf(emptyMap<String, Any?>(), null, mapOf("nested" to emptyMap<String, Any?>()))),
                ),
                TestCase(
                    name = "object list variable default",
                    query = "query(\$inputs: [Input] = [{}, {value: 3}]) { echo(inputs: \$inputs) }",
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `schema defaults remain available when the normalized document is executed`() {
            // Given
            val template = parse("{ echo(input: {}) }")

            // When
            val executable = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val document = compile(executable.topLevelFields)
            val operation = assertIs<OperationDefinition>(document.definitions.single())
            val field = assertIs<Field>(operation.selectionSet.selections.single())
            val resolved = ValuesResolver.getArgumentValues(
                schema.queryType.getFieldDefinition("echo").arguments,
                field.arguments,
                CoercedVariables.emptyVariables(),
                GraphQLContext.getDefault(),
                Locale.ROOT,
            )

            // Then
            assertEquals(setOf("input"), executable.topLevelFields.single().normalizedArguments.keys)
            assertEquals(emptyMap<String, NormalizedInputValue>(), executable.topLevelFields.single().normalizedArguments.getValue("input").value)
            assertEquals(mapOf("limit" to 10, "required" to 20, "input" to mapOf("value" to 30, "required" to 40)), resolved)
        }

        @Test
        fun `schema defaults do not hide missing required variables`() {
            // Given
            val template = parse("query(\$value: Int!) { echo(limit: \$value) }")

            // When
            val legacy = runCatching { template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT) }

            // Then
            assertIs<NonNullableValueCoercedAsNullException>(legacy.exceptionOrNull())
        }

        @Test
        fun `schema defaults do not replace explicit null required input fields`() {
            // Given
            val template = parse("query(\$input: Input) { echo(input: \$input) }")
            val variables = mapOf("input" to mapOf("required" to null))

            // When
            val legacy = runCatching { template.makeLegacyExecutable(variables, GraphQLContext.getDefault(), Locale.ROOT) }

            // Then
            assertIs<NonNullableValueCoercedAsNullException>(legacy.exceptionOrNull())
        }

        private fun parse(query: String): NadelOperation {
            setQuery(schema, query)
            return operation(listOf(rootField()))
        }

        private fun compile(fields: List<ExecutableNormalizedField>): Document {
            return ExecutableNormalizedOperationToAstCompiler.compileToDocument(
                schema,
                OperationDefinition.Operation.QUERY,
                null,
                fields,
            ) { _, _, _ -> false }.document
        }
    }

    @Nested
    inner class DeferredExecutions {
        private val schema = SchemaGenerator.createdMockedSchema(
            """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                type Query { first: Node, second: Node }
                interface Node { id: ID, name: String }
                type A implements Node { id: ID, name: String }
                type B implements Node { id: ID, name: String }
            """.trimIndent(),
        )

        @Test
        fun `materialization preserves a deferred execution shared by siblings`() {
            // Given
            setQuery(schema, "{ first { id name } }")
            val execution = execution("shared")
            val children = listOf("id", "name").map {
                field("A", it, 2, objectTypeNames = linkedSetOf("A", "B"), deferredExecutions = setOf(execution))
            }
            val template = operation(listOf(rootField(children = children)))

            // When
            val fields = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.single().children
            val idExecution = fields.single { it.fieldName == "id" }.deferredExecutions.single()
            val nameExecution = fields.single { it.fieldName == "name" }.deferredExecutions.single()

            // Then
            assertEquals("shared", idExecution.label)
            assertSame(idExecution, nameExecution)
        }

        @Test
        fun `materialization retains separate identical deferred executions`() {
            // Given
            setQuery(schema, "{ first { id } }")
            val id = field(
                "A", "id", 2,
                objectTypeNames = linkedSetOf("A", "B"),
                deferredExecutions = linkedSetOf(execution(null), execution(null)),
            )
            val template = operation(listOf(rootField(children = listOf(id))))

            // When
            val executions = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.single().children.single().deferredExecutions.toList()

            // Then
            assertEquals(2, executions.size)
            assertEquals(listOf(null, null), executions.map { it.label })
            assertNotSame(executions.first(), executions.last())
        }

        @Test
        fun `materialization retains accumulated concrete type conditions`() {
            // Given
            setQuery(schema, "{ first { id } }")
            val id = field(
                "A", "id", 2,
                objectTypeNames = linkedSetOf("A", "B"),
                deferredExecutions = setOf(execution(null)),
            )
            val template = operation(listOf(rootField(children = listOf(id))))

            // When
            val execution = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.single().children.single().deferredExecutions.single()

            // Then
            assertEquals(setOf("A", "B"), execution.possibleTypes.map { it.name }.toSet())
        }

        @Test
        fun `materialization retains independent deferred executions under separate parents`() {
            // Given
            setQuery(schema, "{ first { id } second { id } }")
            val parents = listOf("first", "second").map { name ->
                val id = field(
                    "A", "id", 2,
                    objectTypeNames = linkedSetOf("A", "B"),
                    deferredExecutions = setOf(execution(null)),
                )
                field("Query", name, 1, children = listOf(id))
            }
            val template = operation(parents)

            // When
            val executable = template.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
            val firstExecution = executable.topLevelFields.first().children.single().deferredExecutions.single()
            val secondExecution = executable.topLevelFields.last().children.single().deferredExecutions.single()

            // Then
            assertNotSame(firstExecution, secondExecution)
        }

        private fun execution(label: String?): NadelDeferExecution {
            return NadelDeferExecution(
                label,
                linkedSetOf(schema.getObjectType("A"), schema.getObjectType("B")),
                NadelIncludeDependsOn.True,
            )
        }
    }

    @Nested
    inner class Inclusion {
        private val schema = SchemaGenerator.createdMockedSchema(
            "type Query { node: Node } type Node { first: String, second: String }",
        )

        @TestFactory
        fun `parent and child conditions control materialized fields`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Boolean>,
                val expected: List<Pair<String, List<String>>>,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery(
                    schema,
                    "query(\$parent: Boolean!, \$child: Boolean!) { node @include(if: \$parent) { first @skip(if: \$child) } }",
                )
                val parent = condition("parent")
                val child = field(
                    "Node", "first", 2,
                    include = NadelIncludeDependsOn.And(parent, condition("child", truthy = false)),
                )
                val template = operation(listOf(rootField(children = listOf(child), include = parent)))

                // When
                val materialized = template.makeLegacyExecutable(testCase.variables, GraphQLContext.getDefault(), Locale.ROOT)
                    .topLevelFields.map {
                        it.fieldName to it.children.map { child -> child.fieldName }
                    }

                // Then
                assertEquals(testCase.expected, materialized)
            }

            return listOf(
                TestCase(
                    name = "parent=false, child=false",
                    variables = mapOf("parent" to false, "child" to false),
                    expected = emptyList(),
                ),
                TestCase(
                    name = "parent=false, child=true",
                    variables = mapOf("parent" to false, "child" to true),
                    expected = emptyList(),
                ),
                TestCase(
                    name = "parent=true, child=false",
                    variables = mapOf("parent" to true, "child" to false),
                    expected = listOf("node" to listOf("first")),
                ),
                TestCase(
                    name = "parent=true, child=true",
                    variables = mapOf("parent" to true, "child" to true),
                    expected = listOf("node" to listOf("__typename")),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @TestFactory
        fun `siblings sharing inherited conditions are filtered together`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Boolean>,
                val expected: List<List<String>>,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery(
                    schema,
                    "query(\$parent: Boolean!, \$child: Boolean!) { node @include(if: \$parent) { first second } }",
                )
                val parent = condition("parent")
                val condition = NadelIncludeDependsOn.And(parent, condition("child"))
                val children = listOf("first", "second").map { field("Node", it, 2, include = condition) }
                val template = operation(listOf(rootField(children = children, include = parent)))

                // When
                val materialized = template.makeLegacyExecutable(testCase.variables, GraphQLContext.getDefault(), Locale.ROOT)
                    .topLevelFields.map {
                        it.children.map { child -> child.fieldName }
                    }

                // Then
                assertEquals(testCase.expected, materialized)
            }

            return listOf(
                TestCase(
                    name = "parent=false, child=false",
                    variables = mapOf("parent" to false, "child" to false),
                    expected = emptyList(),
                ),
                TestCase(
                    name = "parent=false, child=true",
                    variables = mapOf("parent" to false, "child" to true),
                    expected = emptyList(),
                ),
                TestCase(
                    name = "parent=true, child=false",
                    variables = mapOf("parent" to true, "child" to false),
                    expected = listOf(listOf("__typename")),
                ),
                TestCase(
                    name = "parent=true, child=true",
                    variables = mapOf("parent" to true, "child" to true),
                    expected = listOf(listOf("first", "second")),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @TestFactory
        fun `merged parent branches preserve their separate child conditions`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Boolean>,
                val expected: List<Pair<String, List<String>>>,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery(
                    schema, "query(\$a: Boolean!, \$b: Boolean!) { node @include(if: \$a) { first } node @include(if: \$b) { second } }",
                )
                val firstCondition = condition("a")
                val secondCondition = condition("b")
                val first = field("Node", "first", 2, include = firstCondition)
                val second = field("Node", "second", 2, include = secondCondition)
                val node = field(
                    "Query", "node", 1,
                    children = listOf(first, second),
                    include = NadelIncludeDependsOn.Or(firstCondition, secondCondition),
                )
                val template = operation(listOf(node))

                // When
                val materialized = template.makeLegacyExecutable(testCase.variables, GraphQLContext.getDefault(), Locale.ROOT)
                    .topLevelFields.map {
                        it.fieldName to it.children.map { child -> child.fieldName }
                    }

                // Then
                assertEquals(testCase.expected, materialized)
            }

            return listOf(
                TestCase(
                    name = "a=false, b=false",
                    variables = mapOf("a" to false, "b" to false),
                    expected = emptyList(),
                ),
                TestCase(
                    name = "a=true, b=false",
                    variables = mapOf("a" to true, "b" to false),
                    expected = listOf("node" to listOf("first")),
                ),
                TestCase(
                    name = "a=false, b=true",
                    variables = mapOf("a" to false, "b" to true),
                    expected = listOf("node" to listOf("second")),
                ),
                TestCase(
                    name = "a=true, b=true",
                    variables = mapOf("a" to true, "b" to true),
                    expected = listOf("node" to listOf("first", "second")),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }
    }

    @Nested
    inner class Directives {
        private val schema = SchemaGenerator.createdMockedSchema(
            """
                directive @tag(value: String!) repeatable on FIELD | INLINE_FRAGMENT | FRAGMENT_SPREAD | FRAGMENT_DEFINITION | QUERY
                directive @operationTimeout(ms: Int!) on QUERY
                type Query { left: Node, right: Node, echo: String }
                interface Node { id: ID, config: Config }
                type A implements Node { id: ID, config: Config }
                type B implements Node { id: ID, config: Config }
                interface Config { name: String, nested(id: ID): Config }
                type X implements Config { name: String, nested(id: ID): Config }
                type Y implements Config { name: String, nested(id: ID): Config }
            """.trimIndent(),
        )

        @Test
        fun `operation directives stay separate from field directives`() {
            // Given
            setQuery(
                schema,
                """
                    query First @tag(value: "first") { echo }
                    query Second @tag(value: "second") @operationTimeout(ms: 700) { echo @tag(value: "field") }
                """.trimIndent(),
                operationName = "Second",
            )
            val echo = rootField()
            directives(echo, definition.selectionSet.getSelectionsOfType(Field::class.java).single().directives)
            val template = operation(listOf(echo))

            // When
            val executable = materialize(template)

            // Then
            assertEquals(setOf("tag", "operationTimeout"), executable.operationDirectives.keys)
            assertEquals("second", executable.operationDirectives.getValue("tag").single().getArgument("value")!!.getValue<String>())
            assertEquals(700, executable.operationDirectives.getValue("operationTimeout").single().getArgument("ms")!!.getValue<Int>())
            assertEquals(listOf("field"), tags(executable, executable.topLevelFields.single()))
        }

        @Test
        fun `materialization resolves directives on parent and child fields independently`() {
            // Given
            setQuery(schema, "query @tag(value: \"operation\") { left { id } }")
            val id = id()
            val parent = rootField(children = listOf(id))
            val firstLeaf = tag("leaf")
            val secondLeaf = tag("leaf")
            directives(parent, listOf(tag("parent")))
            directives(id, listOf(firstLeaf, firstLeaf, secondLeaf, secondLeaf))
            val template = operation(listOf(parent))

            // When
            val executable = materialize(template)

            // Then
            val root = executable.topLevelFields.single()
            assertEquals(2, executable.normalizedFieldToQueryDirectives.size)
            assertEquals("operation", executable.operationDirectives.getValue("tag").single().getArgument("value")!!.getValue<String>())
            assertEquals(listOf("parent"), tags(executable, root))
            assertEquals(listOf("leaf", "leaf"), tags(executable, root.children.single()))
        }

        @Test
        fun `directives from compacted concrete type branches survive materialization`() {
            // Given
            setQuery(schema, "{ left { id } }")
            val id = id()
            directives(id, listOf(tag("A"), tag("B")))
            val template = operationWithChild(id)

            // When
            val executable = materialize(template)

            // Then
            val field = executable.topLevelFields.single().children.single()
            assertEquals(setOf("A", "B"), field.objectTypeNames)
            assertEquals(listOf("A", "B"), tags(executable, field))
        }

        @Test
        fun `directives on narrowed descendants survive materialization`() {
            // Given
            setQuery(schema, "{ left { config { ... on X { name } } } }")
            val name = field("X", "name", 3, narrowedObjectTypeNames = true)
            val config = field("A", "config", 2, objectTypeNames = linkedSetOf("A", "B"), children = listOf(name))
            directives(name, listOf(tag("A"), tag("B")))
            val template = operationWithChild(config)

            // When
            val executable = materialize(template)

            // Then
            val field = executable.topLevelFields.single().children.single().children.single()
            assertEquals(setOf("X"), field.objectTypeNames)
            assertEquals(listOf("A", "B"), tags(executable, field))
        }

        @Test
        fun `directives below narrowed subtrees stay with the matching branch`() {
            // Given
            setQuery(schema, "{ left { config { ... on X { nested(id: \"x\") { name } } ... on Y { nested(id: \"y\") { name } } } } }")
            val nameX = field("X", "name", 4, objectTypeNames = linkedSetOf("X", "Y"))
            val nameY = field("X", "name", 4, objectTypeNames = linkedSetOf("X", "Y"))
            val nestedX = field(
                "X", "nested", 3,
                arguments = listOf(Argument("id", StringValue("x"))),
                children = listOf(nameX), narrowedObjectTypeNames = true,
            )
            val nestedY = field(
                "Y", "nested", 3,
                arguments = listOf(Argument("id", StringValue("y"))),
                children = listOf(nameY), narrowedObjectTypeNames = true,
            )
            val config = field("A", "config", 2, objectTypeNames = linkedSetOf("A", "B"), children = listOf(nestedX, nestedY))
            directives(nameX, listOf(tag("B-X")))
            directives(nameY, listOf(tag("A-Y"), tag("B-Y")))
            val template = operationWithChild(config)

            // When
            val executable = materialize(template)

            // Then
            val fields = executable.topLevelFields.single().children.single().children
            assertEquals(2, fields.size)
            assertEquals(listOf("B-X"), tags(executable, fields.single { it.objectTypeNames == setOf("X") }.children.single()))
            assertEquals(listOf("A-Y", "B-Y"), tags(executable, fields.single { it.objectTypeNames == setOf("Y") }.children.single()))
        }

        @Test
        fun `equal fields under different parents retain independent directive metadata`() {
            // Given
            setQuery(schema, "{ left { id } right { id } }")
            val leftId = id()
            val rightId = id()
            val leftTag = tag("left")
            val rightTag = tag("right")
            directives(leftId, listOf(leftTag, leftTag))
            directives(rightId, listOf(rightTag, rightTag))
            val template = operation(
                listOf(field("Query", "left", 1, children = listOf(leftId)), field("Query", "right", 1, children = listOf(rightId))),
            )

            // When
            val executable = materialize(template)

            // Then
            assertEquals(leftId, rightId)
            assertNotSame(leftId, rightId)
            assertEquals(2, executable.normalizedFieldToQueryDirectives.size)
            assertEquals(listOf("left"), tags(executable, executable.topLevelFields.first().children.single()))
            assertEquals(listOf("right"), tags(executable, executable.topLevelFields.last().children.single()))
        }

        @TestFactory
        fun `field directives retain inherited conditions and variable defaults`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Boolean>,
                val expected: List<String>,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery(schema, "query(\$add: Boolean! = false, \$skip: Boolean! = true) { left { id ... @include(if: \$add) { id @skip(if: \$skip) } } }")
                val id = id()
                val always = tag("always")
                val conditional = tag("conditional")
                directives(id, listOf(always, always))
                directives(
                    id, listOf(conditional, conditional),
                    NadelIncludeDependsOn.And(condition("add"), condition("skip", truthy = false)),
                )
                val template = operationWithChild(id)

                // When
                val executable = materialize(template, testCase.variables)

                // Then
                assertEquals(testCase.expected, tags(executable, executable.topLevelFields.single().children.single()))
            }

            return listOf(
                TestCase(
                    name = "variable defaults",
                    variables = emptyMap(),
                    expected = listOf("always"),
                ),
                TestCase(
                    name = "conditional occurrence included",
                    variables = mapOf("add" to true, "skip" to false),
                    expected = listOf("always", "conditional"),
                ),
                TestCase(
                    name = "conditional occurrence skipped",
                    variables = mapOf("add" to true, "skip" to true),
                    expected = listOf("always"),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `directives from excluded parent occurrences do not leak into merged children`() {
            // Given
            setQuery(schema, "query(\$take: Boolean!) { left @include(if: \$take) { id } left { id } }")
            val id = id()
            directives(id, listOf(tag("conditional")), condition("take"))
            directives(id, listOf(tag("always")))
            val template = operationWithChild(id)

            // When
            val executable = materialize(template, mapOf("take" to false))

            // Then
            assertEquals(listOf("always"), tags(executable, executable.topLevelFields.single().children.single()))
        }

        @Test
        fun `materialization excludes directive entries for skipped fields and placeholders`() {
            // Given
            setQuery(schema, "query(\$a: Boolean!, \$b: Boolean!) { left { ... on A { id @include(if: \$a) } ... on B { id @include(if: \$b) } } }")
            val first = field("A", "id", 2, include = condition("a"), narrowedObjectTypeNames = true)
            val second = field("B", "id", 2, include = condition("b"), narrowedObjectTypeNames = true)
            directives(first, listOf(tag("A")))
            directives(second, listOf(tag("B")))
            val template = operation(listOf(rootField(children = listOf(first, second))))

            // When
            val included = materialize(template, mapOf("a" to false, "b" to true))
            val excluded = materialize(template, mapOf("a" to false, "b" to false))

            // Then
            val field = included.topLevelFields.single().children.single()
            assertEquals(setOf("B"), field.objectTypeNames)
            assertEquals(1, included.normalizedFieldToQueryDirectives.size)
            assertSame(field, included.normalizedFieldToQueryDirectives.keys.single())
            assertEquals(listOf("B"), tags(included, field))
            assertEquals(NadelField.placeholderTypenameField, excluded.topLevelFields.single().children.single().resultKey)
            assertEquals(0, excluded.normalizedFieldToQueryDirectives.size)
        }

        @Test
        fun `repeatable identical directives remain separate but type projections do not duplicate them`() {
            // Given
            setQuery(schema, "{ left { id } }")
            val id = id()
            val first = tag("same")
            val second = tag("same")
            directives(id, listOf(first, second, first, second))
            val template = operationWithChild(id)

            // When
            val executable = materialize(template)

            // Then
            val field = executable.topLevelFields.single().children.single()
            val directives = assertNotNull(executable.getQueryDirectives(field)).getImmediateAppliedDirective("tag")
            assertEquals(listOf("same", "same"), tags(executable, field))
            assertNotSame(directives.first(), directives.last())
        }

        @Test
        fun `a reused directive is included once when multiple occurrences are active`() {
            // Given
            setQuery(schema, "query(\$first: Boolean!, \$second: Boolean!) { left { id @include(if: \$first) id @include(if: \$second) } }")
            val id = id()
            val directive = tag("shared")
            directives(id, listOf(directive, directive), condition("first"))
            directives(id, listOf(directive, directive), condition("second"))
            val template = operationWithChild(id)

            // When
            val executable = materialize(template, mapOf("first" to true, "second" to true))

            // Then
            assertEquals(listOf("shared"), tags(executable, executable.topLevelFields.single().children.single()))
        }

        @Test
        fun `materializations use their own executable keys without mutating cached metadata`() {
            // Given
            setQuery(schema, "{ left { id } }")
            val id = id()
            val directive = tag("shared")
            directives(id, listOf(directive, directive))
            val template = operationWithChild(id)
            val cachedDirectives = template.fieldDirectives.getValue(id)

            // When
            val first = materialize(template)
            val second = materialize(template)

            // Then
            val firstId = first.topLevelFields.single().children.single()
            val secondId = second.topLevelFields.single().children.single()
            assertNotSame(firstId, secondId)
            assertSame(firstId, first.normalizedFieldToQueryDirectives.keys.single())
            assertSame(secondId, second.normalizedFieldToQueryDirectives.keys.single())
            assertEquals(null, first.getQueryDirectives(secondId))
            assertSame(cachedDirectives, template.fieldDirectives.getValue(id))
            assertEquals(2, cachedDirectives.size)
            assertEquals(listOf("shared"), tags(first, firstId))
            assertEquals(listOf("shared"), tags(second, secondId))
            assertNotSame(first.getQueryDirectives(firstId), second.getQueryDirectives(secondId))
        }

        private fun id(): NadelField {
            return field("A", "id", 2, objectTypeNames = linkedSetOf("A", "B"))
        }

        private fun operationWithChild(child: NadelField): NadelOperation {
            return operation(listOf(field("Query", "left", 1, children = listOf(child))))
        }

        private fun materialize(template: NadelOperation, variables: Map<String, Any?> = emptyMap()): ExecutableNormalizedOperation {
            return template.makeLegacyExecutable(variables, GraphQLContext.getDefault(), Locale.ROOT)
        }

        private fun tag(value: String): Directive {
            return Directive.newDirective().name("tag").arguments(listOf(Argument("value", StringValue(value)))).build()
        }

        private fun tags(operation: ExecutableNormalizedOperation, field: ExecutableNormalizedField): List<String> {
            return assertNotNull(operation.getQueryDirectives(field)).getImmediateAppliedDirective("tag").map {
                assertNotNull(assertNotNull(it.getArgument("value")).getValue<String>())
            }
        }
    }

    private lateinit var operationSchema: GraphQLSchema
    private lateinit var definition: OperationDefinition
    private var variableDefinitions = emptyMap<String, VariableDefinition>()
    private var fieldDirectives = IdentityHashMap<NadelField, MutableList<NadelConditionalDirective>>()
    private val operationKind: NadelOperationKind
        get() = NadelOperationKind.entries.single { it.astOperation == definition.operation }

    private fun setQuery(schema: GraphQLSchema, query: String, operationName: String? = null) {
        operationSchema = schema
        val definitions = Parser.parse(query).getDefinitionsOfType(OperationDefinition::class.java)
        definition = if (operationName == null) definitions.single() else definitions.single { it.name == operationName }
        variableDefinitions = definition.variableDefinitions.associateBy { it.name }
        fieldDirectives = IdentityHashMap()
    }

    private fun field(
        parentType: String,
        fieldName: String,
        level: Int,
        alias: String? = null,
        arguments: List<Argument> = emptyList(),
        children: List<NadelField> = emptyList(),
        objectTypeNames: Set<String> = setOf(parentType),
        narrowedObjectTypeNames: Boolean = false,
        include: NadelIncludeDependsOn = NadelIncludeDependsOn.True,
        deferredExecutions: Set<NadelDeferExecution> = emptySet(),
    ): NadelField {
        val definition = operationSchema.getField(operationSchema.getObjectType(parentType), fieldName)!!
        return NadelField(
            schema = operationSchema,
            variableDefinitions = variableDefinitions,
            objectTypeNames = objectTypeNames,
            narrowedObjectTypeNames = narrowedObjectTypeNames,
            fieldName = fieldName,
            alias = alias,
            arguments = arguments.associate { argument ->
                argument.name to NadelArgument.from(argument, definition.getArgument(argument.name)!!, variableDefinitions)
            },
            children = children.groupBy { it.resultKey }.mapValues { (_, fields) -> fields.toSet() },
            include = include,
            deferredExecutions = deferredExecutions,
            level = level,
            deferredExecutionConditions = emptyMap(),
        )
    }

    private fun rootField(
        children: List<NadelField> = emptyList(),
        include: NadelIncludeDependsOn = NadelIncludeDependsOn.True,
    ): NadelField {
        val selection = definition.selectionSet.getSelectionsOfType(Field::class.java).single()
        return field(
            parentType = operationKind.getType(operationSchema)!!.name,
            fieldName = selection.name,
            level = 1,
            alias = selection.alias,
            arguments = selection.arguments,
            children = children,
            include = include,
        )
    }

    private fun condition(variable: String, truthy: Boolean = true): NadelIncludeDependsOn {
        return NadelIncludeDependsOn.from(VariableReference(variable), truthy, variableDefinitions)
    }

    private fun directives(
        field: NadelField,
        directives: List<Directive>,
        condition: NadelIncludeDependsOn = NadelIncludeDependsOn.True,
    ) {
        fieldDirectives.getOrPut(field) { mutableListOf() }.addAll(
            directives.map { NadelConditionalDirective(condition, it) },
        )
    }

    private fun operation(fields: List<NadelField>): NadelOperation {
        return NadelOperation(
            schema = operationSchema,
            variableDefinitions = definition.variableDefinitions,
            operationKind = operationKind,
            operationName = definition.name,
            topLevelFields = fields,
            fieldDirectives = fieldDirectives,
            operationDirectives = definition.directives,
        )
    }
}
