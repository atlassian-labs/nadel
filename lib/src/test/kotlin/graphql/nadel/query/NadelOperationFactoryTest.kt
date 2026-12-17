package graphql.nadel.query

import graphql.GraphQLContext
import graphql.execution.UnknownOperationException
import graphql.language.Document
import graphql.nadel.query.argument.NadelArgument
import graphql.nadel.query.argument.NadelArgumentArrayValue
import graphql.nadel.query.argument.NadelArgumentObjectValue
import graphql.nadel.query.argument.NadelArgumentValue
import graphql.nadel.query.argument.NadelArgumentVariableReference
import graphql.nadel.schema.NeverWiringFactory
import graphql.parser.Parser
import graphql.schema.GraphQLSchema
import graphql.schema.idl.RuntimeWiring
import graphql.schema.idl.SchemaGenerator
import graphql.schema.idl.SchemaParser
import graphql.validation.Validator
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import java.math.BigInteger
import java.util.Locale
import java.util.function.Function
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NadelOperationFactoryTest {
    @TestFactory
    fun `sibling fields resolve their shared type conditions once`(): List<DynamicTest> {
        data class TestCase(
            val legacyDeferMerging: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            val schema = SchemaGenerator.createdMockedSchema(
                """
                    type Query { items: [Item!]! }
                    interface Item { id: ID!, name: String }
                    type A implements Item { id: ID!, name: String }
                    type B implements Item { id: ID!, name: String }
                    type C implements Item { id: ID!, name: String }
                """.trimIndent(),
            )
            var conditionLookups = 0
            val cacheFactory = object : NadelOperationFactoryCache.Factory by NadelOperationFactoryLocalCache {
                override fun <K : Any, V : Any> createObjectTypeConditionsCache(): MutableMap<K, V> {
                    return object : HashMap<K, V>() {
                        override fun computeIfAbsent(key: K, mappingFunction: Function<in K, out V>): V {
                            conditionLookups++
                            return super.computeIfAbsent(key, mappingFunction)
                        }
                    }
                }
            }
            val cache = NadelOperationFactoryCache(cacheFactory)
            val factory = NadelOperationFactory(
                schema = schema,
                document = Parser.parse(
                    """
                        {
                            items {
                                id
                                name
                                otherId: id
                            }
                        }
                    """.trimIndent(),
                ),
                operationName = null,
                maxFieldCount = 100,
                maxDepthCount = 10,
                deferSupport = true,
                cache = cache,
                legacyDeferMerging = testCase.legacyDeferMerging,
            )

            // When
            val children = factory.create().topLevelFields.single().children.values.flatten()

            // Then
            assertEquals(2, conditionLookups)
            assertEquals(listOf("id", "name", "otherId"), children.map { it.resultKey })
            assertEquals(List(3) { setOf("A", "B", "C") }, children.map { it.objectTypeNames })
        }

        return listOf(false, true)
            .map { legacyDeferMerging ->
                TestCase(legacyDeferMerging = legacyDeferMerging)
            }
            .map { testCase ->
                DynamicTest.dynamicTest(testCase.toString()) {
                    execute(testCase)
                }
            }
    }

    @TestFactory
    fun `operation names come from the selected definition`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val requestedOperationName: String?,
            val expectedOperationName: String?,
        )

        fun execute(testCase: TestCase) {
            // Given
            val factory = NadelOperationFactory(
                schema = schema,
                document = Parser.parse(testCase.query),
                operationName = testCase.requestedOperationName,
                maxFieldCount = 100,
                maxDepthCount = 10,
                deferSupport = true,
                cache = null,
                legacyDeferMerging = false,
            )

            // When
            val operation = factory.create()
            val normalized = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)

            // Then
            assertEquals(testCase.expectedOperationName, operation.operationName)
            assertEquals(testCase.expectedOperationName, normalized.operationName)
        }

        return listOf(
            TestCase(
                name = "anonymous operation",
                query = """
                    {
                        items {
                            id
                        }
                    }
                """.trimIndent(),
                requestedOperationName = null,
                expectedOperationName = null,
            ),
            TestCase(
                name = "named operation without a requested operation name",
                query = """
                    query Named {
                        items {
                            id
                        }
                    }
                """.trimIndent(),
                requestedOperationName = null,
                expectedOperationName = "Named",
            ),
            TestCase(
                name = "explicitly requested operation",
                query = """
                    query First {
                        items {
                            id
                        }
                    }

                    query Second {
                        items {
                            name
                        }
                    }
                """.trimIndent(),
                requestedOperationName = "Second",
                expectedOperationName = "Second",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `ordinary fragments preserve the enclosing defer execution`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val expectedLabel: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val operation = assertNotNull(parseOperation(schema, testCase.query))

            // When
            val field = operation.topLevelFields.single()
            val executable = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.single()

            // Then
            assertEquals(listOf(testCase.expectedLabel), field.deferredExecutions.map { it.label })
            assertEquals<List<String?>>(listOf(testCase.expectedLabel), executable.deferredExecutions.map { it.label })
            assertEquals(emptyList(), executable.children.flatMap { it.deferredExecutions })
        }

        return listOf(
            TestCase(
                name = "named fragment inside named defer",
                query = """
                    {
                        ...Outer @defer(label: "outer")
                    }
                    fragment Outer on Query {
                        ...Inner
                    }
                    fragment Inner on Query {
                        items { id }
                    }
                """.trimIndent(),
                expectedLabel = "outer",
            ),
            TestCase(
                name = "inline fragment inside named defer",
                query = """
                    {
                        ...Outer @defer(label: "outer")
                    }
                    fragment Outer on Query {
                        ... on Query {
                            items { id }
                        }
                    }
                """.trimIndent(),
                expectedLabel = "outer",
            ),
            TestCase(
                name = "named fragment inside inline defer",
                query = """
                    {
                        ... @defer(label: "outer") {
                            ...Inner
                        }
                    }
                    fragment Inner on Query {
                        items { id }
                    }
                """.trimIndent(),
                expectedLabel = "outer",
            ),
            TestCase(
                name = "inline fragment inside inline defer",
                query = """
                    {
                        ... @defer(label: "outer") {
                            ... on Query {
                                items { id }
                            }
                        }
                    }
                """.trimIndent(),
                expectedLabel = "outer",
            ),
            TestCase(
                name = "inner named defer takes precedence",
                query = """
                    {
                        ... @defer(label: "outer") {
                            ...Inner @defer(label: "inner")
                        }
                    }
                    fragment Inner on Query {
                        items { id }
                    }
                """.trimIndent(),
                expectedLabel = "inner",
            ),
            TestCase(
                name = "inner inline defer takes precedence",
                query = """
                    {
                        ... @defer(label: "outer") {
                            ... @defer(label: "inner") {
                                items { id }
                            }
                        }
                    }
                """.trimIndent(),
                expectedLabel = "inner",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `defer execution identity scopes merged children`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val expected: List<Pair<String?, List<String>>>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val operation = assertNotNull(parseOperation(schema, testCase.query))

            // When
            val templateGroups = operation.topLevelFields.map { field ->
                field.deferredExecutions.single().label to field.children.values.flatten().map { it.fieldName }
            }
            val executableGroups = operation.makeLegacyExecutable(emptyMap(), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.map { field ->
                    field.deferredExecutions.single().label to field.children.map { it.fieldName }
                }

            // Then
            assertEquals(testCase.expected, templateGroups)
            assertEquals(testCase.expected, executableGroups)
        }

        return listOf(
            TestCase(
                name = "separate labelled inline executions",
                query = """
                    {
                        ... @defer(label: "first") {
                            items { id }
                        }
                        ... @defer(label: "second") {
                            items { name }
                        }
                    }
                """.trimIndent(),
                expected = listOf("first" to listOf("id"), "second" to listOf("name")),
            ),
            TestCase(
                name = "separate labelled named executions",
                query = """
                    {
                        ...First @defer(label: "first")
                        ...Second @defer(label: "second")
                    }
                    fragment First on Query {
                        items { id }
                    }
                    fragment Second on Query {
                        items { name }
                    }
                """.trimIndent(),
                expected = listOf("first" to listOf("id"), "second" to listOf("name")),
            ),
            TestCase(
                name = "unlabelled executions remain distinct",
                query = """
                    {
                        ... @defer {
                            items { id }
                        }
                        ... @defer {
                            items { name }
                        }
                    }
                """.trimIndent(),
                expected = listOf(null to listOf("id"), null to listOf("name")),
            ),
            TestCase(
                name = "reused execution still merges its fields",
                query = """
                    {
                        ...Shared
                        ...Shared
                    }
                    fragment Shared on Query {
                        ... @defer(label: "shared") {
                            items { id }
                        }
                    }
                """.trimIndent(),
                expected = listOf("shared" to listOf("id")),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `conditional defer fallbacks merge before materialization`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val condition: String,
            val variableDefinitions: String,
            val variables: List<Map<String, Boolean>>,
            val expectedDeferred: List<Boolean>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val schema = buildSchema(
                """
                    directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                    type Query {
                        catalog: Catalog
                    }
                    type Catalog {
                        items(filter: ItemFilter): ItemCollection
                    }
                    input ItemFilter {
                        active: Boolean
                    }
                    type ItemCollection {
                        page(size: Int): ItemPage
                    }
                    type ItemPage {
                        totalCount: Int
                    }
                """.trimIndent(),
            )
            val query = """
                query Probe${testCase.variableDefinitions} {
                    aliasedCatalog: catalog {
                        ...Items @defer(if: ${testCase.condition}, label: "items")
                        selectedItems: items(filter: { active: true }) @skip(if: ${testCase.condition}) {
                            page(size: 10) {
                                totalCount
                            }
                        }
                    }
                }
                fragment Items on Catalog {
                    selectedItems: items(filter: { active: true }) {
                        page(size: 10) {
                            totalCount
                        }
                    }
                }
            """.trimIndent()
            val operation = assertNotNull(parseOperation(schema = schema, query = query))
            val templateDetails = printDetails(operation)

            // When
            val results = testCase.variables.map { variables ->
                val executable = operation.makeLegacyExecutable(
                    variables = variables,
                    graphQLContext = GraphQLContext.getDefault(),
                    locale = Locale.ROOT,
                )
                executable to compileToDocument(
                    schema = schema,
                    operationName = executable.operationName,
                    fields = executable.topLevelFields,
                    operationKind = executable.operation,
                )
            }

            // Then
            assertEquals(testCase.expectedDeferred.size, results.size)
            results.forEachIndexed { index, (executable, compiled) ->
                val (document, variables) = compiled
                assertEquals(emptyList(), Validator().validateDocument(schema, document, Locale.ROOT))
                assertEquals(mapOf("v0" to BigInteger.TEN, "v1" to mapOf("active" to true)), variables)
                val catalog = executable.topLevelFields.single()
                val items = catalog.children.single()
                assertEquals("aliasedCatalog", catalog.resultKey)
                assertEquals("selectedItems", items.resultKey)
                assertEquals<List<String?>>(
                    if (testCase.expectedDeferred[index]) listOf("items") else emptyList(),
                    items.deferredExecutions.map { it.label },
                )
                assertEquals(listOf("page"), items.children.map { it.fieldName })
                assertEquals(listOf("totalCount"), items.children.single().children.map { it.fieldName })
            }
            assertEquals(templateDetails, printDetails(operation))
        }

        return listOf(
            TestCase(
                name = "one cached operation materialized false true false",
                condition = "\$deferItems",
                variableDefinitions = "(\$deferItems: Boolean!)",
                variables = listOf(
                    mapOf("deferItems" to false),
                    mapOf("deferItems" to true),
                    mapOf("deferItems" to false),
                ),
                expectedDeferred = listOf(false, true, false),
            ),
            TestCase(
                name = "constant false",
                condition = "false",
                variableDefinitions = "",
                variables = listOf(emptyMap()),
                expectedDeferred = listOf(false),
            ),
            TestCase(
                name = "constant true",
                condition = "true",
                variableDefinitions = "",
                variables = listOf(emptyMap()),
                expectedDeferred = listOf(true),
            ),
            TestCase(
                name = "default false",
                condition = "\$deferItems",
                variableDefinitions = "(\$deferItems: Boolean! = false)",
                variables = listOf(emptyMap(), mapOf("deferItems" to true), emptyMap()),
                expectedDeferred = listOf(false, true, false),
            ),
            TestCase(
                name = "default true",
                condition = "\$deferItems",
                variableDefinitions = "(\$deferItems: Boolean! = true)",
                variables = listOf(emptyMap(), mapOf("deferItems" to false), emptyMap()),
                expectedDeferred = listOf(true, false, true),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `nested defer fallbacks use the nearest enabled delivery parent`(): List<DynamicTest> {
        data class TestCase(
            val outer: Boolean,
            val middle: Boolean,
            val inner: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (outer, middle, inner) = testCase
            val schema = buildSchema(
                """
                    directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                    type Query {
                        item: Item
                    }
                    type Item {
                        id: ID
                        name: String
                        bio: String
                        tag: String
                    }
                """.trimIndent(),
            )
            val operation = assertNotNull(
                parseOperation(
                    schema = schema,
                    query = """
                        query Nested(${'$'}outer: Boolean!, ${'$'}middle: Boolean!, ${'$'}inner: Boolean!) {
                            item {
                                id
                                ... @defer(if: ${'$'}outer, label: "outer") {
                                    name
                                    ... @defer(if: ${'$'}middle, label: "middle") {
                                        bio
                                        ... @defer(if: ${'$'}inner, label: "inner") {
                                            tag
                                        }
                                    }
                                }
                            }
                        }
                    """.trimIndent(),
                ),
            )
            val templateChildren = operation.topLevelFields.single().children.values.flatten()
            val executions = templateChildren.flatMap { it.deferredExecutions }.associateBy { it.label }

            // When
            val executable = operation.makeLegacyExecutable(
                variables = mapOf("outer" to outer, "middle" to middle, "inner" to inner),
                graphQLContext = GraphQLContext.getDefault(),
                locale = Locale.ROOT,
            )
            val (document) = compileToDocument(
                schema = schema,
                operationName = executable.operationName,
                fields = executable.topLevelFields,
                operationKind = executable.operation,
            )

            // Then
            val outerLabel = if (outer) "outer" else null
            val middleLabel = if (middle) "middle" else outerLabel
            val innerLabel = if (inner) "inner" else middleLabel
            val children = executable.topLevelFields.single().children
            assertEquals(4, children.size)
            assertEquals(
                mapOf("id" to null, "name" to outerLabel, "bio" to middleLabel, "tag" to innerLabel),
                children.associate { it.resultKey to it.deferredExecutions.singleOrNull()?.label },
            )
            assertEquals(10, templateChildren.size)
            assertSame(executions.getValue("outer"), executions.getValue("middle").parent)
            assertSame(executions.getValue("middle"), executions.getValue("inner").parent)
            assertEquals(emptyList(), Validator().validateDocument(schema, document, Locale.ROOT))
        }

        return listOf(false, true).flatMap { outer ->
            listOf(false, true).flatMap { middle ->
                listOf(false, true).map { inner ->
                    TestCase(outer = outer, middle = middle, inner = inner)
                }
            }
        }.map { testCase ->
            DynamicTest.dynamicTest(testCase.toString()) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `defer contributions preserve inherited inclusion and separate child conditions`(): List<DynamicTest> {
        data class TestCase(
            val defer: Boolean,
            val parent: Boolean,
            val take: Boolean,
            val skip: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            val (defer, parent, take, skip) = testCase
            val schema = buildSchema(
                """
                    directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                    type Query {
                        item: Item
                        other: String
                    }
                    type Item {
                        id: ID
                        name: String
                    }
                """.trimIndent(),
            )
            val operation = assertNotNull(
                parseOperation(
                    schema = schema,
                    query = """
                        query Included(${'$'}defer: Boolean!, ${'$'}parent: Boolean!, ${'$'}take: Boolean!, ${'$'}skip: Boolean!) {
                            selected: item {
                                id
                            }
                            ... @include(if: ${'$'}parent) {
                                ...Details @defer(if: ${'$'}defer, label: "details") @include(if: ${'$'}take)
                            }
                        }
                        fragment Details on Query {
                            selected: item @skip(if: ${'$'}skip) {
                                name
                            }
                            other
                        }
                    """.trimIndent(),
                ),
            )

            // When
            val executable = operation.makeLegacyExecutable(
                variables = mapOf("defer" to defer, "parent" to parent, "take" to take, "skip" to skip),
                graphQLContext = GraphQLContext.getDefault(),
                locale = Locale.ROOT,
            )
            val (document) = compileToDocument(
                schema = schema,
                operationName = executable.operationName,
                fields = executable.topLevelFields,
                operationKind = executable.operation,
            )

            // Then
            val expected = linkedMapOf<Pair<String?, String>, List<String>>(
                (null to "selected") to listOf("id"),
            )
            if (parent && take) {
                val label = if (defer) "details" else null
                if (!skip) {
                    expected[label to "selected"] = if (defer) listOf("name") else listOf("id", "name")
                }
                expected[label to "other"] = emptyList()
            }
            assertEquals(expected.size, executable.topLevelFields.size)
            assertEquals(
                expected,
                executable.topLevelFields.associate { field ->
                    (field.deferredExecutions.singleOrNull()?.label to field.resultKey) to field.children.map { it.fieldName }
                },
            )
            assertEquals(emptyList(), Validator().validateDocument(schema, document, Locale.ROOT))
        }

        return listOf(false, true).flatMap { defer ->
            listOf(false, true).flatMap { parent ->
                listOf(false, true).flatMap { take ->
                    listOf(false, true).map { skip ->
                        TestCase(defer = defer, parent = parent, take = take, skip = skip)
                    }
                }
            }
        }.map { testCase ->
            DynamicTest.dynamicTest(testCase.toString()) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `defer fallback copies retain narrowed runtime types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val defer: Boolean,
        )

        fun execute(testCase: TestCase) {
            // Given
            val operation = assertNotNull(
                parseOperation(
                    schema = schema,
                    query = """
                        query Narrowed(${'$'}defer: Boolean!) {
                            items {
                                id
                                ... on Subset @defer(if: ${'$'}defer, label: "subset") {
                                    displayName: name
                                }
                            }
                        }
                    """.trimIndent(),
                ),
            )

            // When
            val executable = operation.makeLegacyExecutable(
                variables = mapOf("defer" to testCase.defer),
                graphQLContext = GraphQLContext.getDefault(),
                locale = Locale.ROOT,
            )
            val (document) = compileToDocument(
                schema = schema,
                operationName = executable.operationName,
                fields = executable.topLevelFields,
                operationKind = executable.operation,
            )

            // Then
            val fields = executable.topLevelFields.single().children
            assertEquals(2, fields.size)
            val name = fields.single { it.resultKey == "displayName" }
            assertEquals(setOf("A", "B"), name.objectTypeNames)
            assertEquals<List<String?>>(if (testCase.defer) listOf("subset") else emptyList(), name.deferredExecutions.map { it.label })
            assertEquals(emptyList(), Validator().validateDocument(schema, document, Locale.ROOT))
        }

        return listOf(
            TestCase(name = "fallback", defer = false),
            TestCase(name = "deferred", defer = true),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `parses a simple query with one field`() {
        // Given
        val schema = """
            type Query {
                echo: String
            }
        """.trimIndent()
        val query = """
            query MyQuery {
                echo
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='MyQuery'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='echo'
                    alias=null
                    arguments={}
                    include=True
                    children=[]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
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
            val query = testCase.inputQuery

            // When
            val result = parseOperation(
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
                query = query,
            )

            // Then
            assertNotNull(result)

            println(printDetails(result))
            assertEquals(testCase.expectedQuery, printDetails(result))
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
                    NadelOperation(
                        operation=Query
                        operationName='GetFriend'
                        topLevelFields=[
                            NadelField(
                                objectTypeNames=[Query]
                                fieldName='animal'
                                alias=null
                                arguments={}
                                include=True
                                children=[
                                    NadelField(
                                        objectTypeNames=[Dog]
                                        fieldName='friend'
                                        alias=null
                                        arguments={}
                                        include=True
                                        children=[
                                            NadelField(
                                                objectTypeNames=[Cat, Dog]
                                                fieldName='name'
                                                alias=null
                                                arguments={}
                                                include=True
                                                children=[]
                                            )
                                        ]
                                    )
                                    NadelField(
                                        objectTypeNames=[Cat]
                                        fieldName='friend'
                                        alias=null
                                        arguments={}
                                        include=True
                                        children=[
                                            NadelField(
                                                objectTypeNames=[Cat]
                                                fieldName='meow'
                                                alias=null
                                                arguments={}
                                                include=True
                                                children=[]
                                            )
                                        ]
                                    )
                                ]
                            )
                        ]
                    )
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
                    NadelOperation(
                        operation=Query
                        operationName='GetFriend'
                        topLevelFields=[
                            NadelField(
                                objectTypeNames=[Query]
                                fieldName='animal'
                                alias=null
                                arguments={}
                                include=True
                                children=[
                                    NadelField(
                                        objectTypeNames=[Cat]
                                        fieldName='friend'
                                        alias=null
                                        arguments={}
                                        include=True
                                        children=[
                                            NadelField(
                                                objectTypeNames=[Cat]
                                                fieldName='meow'
                                                alias=null
                                                arguments={}
                                                include=True
                                                children=[]
                                            )
                                        ]
                                    )
                                ]
                            )
                        ]
                    )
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
                    NadelOperation(
                        operation=Query
                        operationName='GetFriend'
                        topLevelFields=[
                            NadelField(
                                objectTypeNames=[Query]
                                fieldName='animal'
                                alias=null
                                arguments={}
                                include=True
                                children=[
                                    NadelField(
                                        objectTypeNames=[Cat, Dog]
                                        fieldName='friend'
                                        alias=null
                                        arguments={}
                                        include=True
                                        children=[
                                            NadelField(
                                                objectTypeNames=[Cat, Dog]
                                                fieldName='name'
                                                alias=null
                                                arguments={}
                                                include=True
                                                children=[]
                                            )
                                            NadelField(
                                                objectTypeNames=[Cat]
                                                fieldName='meow'
                                                alias=null
                                                arguments={}
                                                include=True
                                                children=[]
                                            )
                                        ]
                                    )
                                ]
                            )
                        ]
                    )
                """.trimIndent(),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `merge fields from different fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
            {
                animal {
                  ... on Dog {
                    name
                  }
                  ... on Cat {
                    name
                  }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName=null
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='animal'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[Dog, Cat]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses a query with multiple fields`() {
        // Given
        val schema = """
            type Query {
                echo: String
                hello: String
                world: Int
            }
        """.trimIndent()
        val query = """
            query MyQuery {
                echo
                hello
                world
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='MyQuery'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='echo'
                    alias=null
                    arguments={}
                    include=True
                    children=[]
                )
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='hello'
                    alias=null
                    arguments={}
                    include=True
                    children=[]
                )
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='world'
                    alias=null
                    arguments={}
                    include=True
                    children=[]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses a query with aliased field`() {
        // Given
        val schema = """
            type Query {
                echo: String
            }
        """.trimIndent()
        val query = """
            query MyQuery {
                myAlias: echo
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='MyQuery'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='echo'
                    alias='myAlias'
                    arguments={}
                    include=True
                    children=[]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses a query with nested fields`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query MyQuery {
                user {
                    id
                    name
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='MyQuery'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses a mutation`() {
        // Given
        val schema = """
            type Query {
                echo: String
            }
            type Mutation {
                update: String
            }
        """.trimIndent()
        val query = """
            mutation MyMutation {
                update
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Mutation
            operationName='MyMutation'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Mutation]
                    fieldName='update'
                    alias=null
                    arguments={}
                    include=True
                    children=[]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `returns null for invalid operation name`() {
        // Given
        val schema = """
            type Query {
                echo: String
            }
        """.trimIndent()
        val query = """
            query MyQuery {
                echo
            }
        """.trimIndent()

        // When
        val ex = assertFails {
            parseOperation(
                schema = schema,
                query = query,
                operationName = "NonExistentOperation",
            )
        }

        // Then
        assertTrue(ex is UnknownOperationException)
    }

    @Test
    fun `parses deeply nested query with arguments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
            query GetUser {
                user(id: "123") {
                    id
                    name
                    posts {
                        title
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={
                        id=NadelArgumentStringValue(value=123)
                    }
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='posts'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Post]
                                    fieldName='title'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    // ============ Fragment Tests with Type Conditions ============

    @Test
    fun `parses named fragment with type condition`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
            query GetNode {
                node {
                    id
                    ...UserFragment
                }
            }
            fragment UserFragment on User {
                name
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetNode'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='node'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses inline fragment with type condition that narrows down type`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetNode'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='node'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[Post, User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses redundant type conditions on same field`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses generic interface then specific implementation type condition`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetNode'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='node'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[Dog]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Dog]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Dog]
                            fieldName='breed'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `type condition on impossible type is filtered out`() {
        // Given
        val schema = """
            type Query {
                user: User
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
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    id
                    ... on Node {
                        ... on Post {
                            name
                        }
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `can select generic interface on object type`() {
        // Given
        val schema = """
            type Query {
                user: User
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
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    ... on Node {
                      id
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    // ============ Field Merging Tests ============

    @Test
    fun `merges identical fields with same merge key`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    id
                    id
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `does not merge fields with different aliases`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    userId: id
                    id
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias='userId'
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `does not merge fields with different arguments`() {
        // Given
        val schema = """
            type Query {
                user(id: ID!): User
            }
            type User {
                id: ID!
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user1: user(id: "1") {
                    id
                }
                user2: user(id: "2") {
                    id
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias='user1'
                    arguments={
                        id=NadelArgumentStringValue(value=1)
                    }
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias='user2'
                    arguments={
                        id=NadelArgumentStringValue(value=2)
                    }
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges fields with same alias and arguments`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                myUser: user {
                    id
                }
                myUser: user {
                    name
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias='myUser'
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `does not merge fields with different type conditions`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
            query GetNode {
                node {
                    ... on User {
                        name
                    }
                    ... on Post {
                        name: title
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetNode'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='node'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias='name'
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges fragment spreads with same base fields`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
                email: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    ...UserFields
                    ...UserDetails
                }
            }
            fragment UserFields on User {
                id
                name
            }
            fragment UserDetails on User {
                email
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='email'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges overlapping fragment spreads`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser {
                user {
                    ...UserFields
                    ...UserFields
                }
            }
            fragment UserFields on User {
                id
                name
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    // ============ Skip and Include Directive Tests ============

    @Test
    fun `parses field with skip directive`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip: Boolean!) {
                user {
                    id
                    name @skip(if: ${'$'}skip)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=VariableFalse(name=skip, default=null)
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses field with include directive`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}includeDetails: Boolean!) {
                user {
                    id
                    name @include(if: ${'$'}includeDetails)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=VariableTrue(name=includeDetails, default=null)
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses field with both skip and include directives`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                name: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip: Boolean!, ${'$'}include: Boolean!) {
                user {
                    id @skip(if: ${'$'}skip)
                    name @include(if: ${'$'}include)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=VariableFalse(name=skip, default=null)
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=VariableTrue(name=include, default=null)
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges fields with different skip directives using Or`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip1: Boolean!, ${'$'}skip2: Boolean!) {
                user {
                    id @skip(if: ${'$'}skip1)
                    id @skip(if: ${'$'}skip2)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=Or(first=VariableFalse(name=skip1, default=null), second=VariableFalse(name=skip2, default=null))
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges fields with different include directives using Or`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}include1: Boolean!, ${'$'}include2: Boolean!) {
                user {
                    id @include(if: ${'$'}include1)
                    id @include(if: ${'$'}include2)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=Or(first=VariableTrue(name=include1, default=null), second=VariableTrue(name=include2, default=null))
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges field with skip and field without skip keeping unconditional one`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip: Boolean!) {
                user {
                    id
                    id @skip(if: ${'$'}skip)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges field with include and field without include keeping unconditional one`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}include: Boolean!) {
                user {
                    id
                    id @include(if: ${'$'}include)
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges children of merged fields with same skip directives`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                profile: Profile
            }
            type Profile {
                bio: String
                avatar: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip: Boolean!) {
                user {
                    profile @skip(if: ${'$'}skip) {
                        bio
                    }
                    profile @skip(if: ${'$'}skip) {
                        avatar
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='profile'
                            alias=null
                            arguments={}
                            include=VariableFalse(name=skip, default=null)
                            children=[
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='bio'
                                    alias=null
                                    arguments={}
                                    include=VariableFalse(name=skip, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='avatar'
                                    alias=null
                                    arguments={}
                                    include=VariableFalse(name=skip, default=null)
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges children when parent fields have different skip directives using Or`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                id: ID!
                profile: Profile
            }
            type Profile {
                bio: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip1: Boolean!, ${'$'}skip2: Boolean!) {
                user {
                    profile @skip(if: ${'$'}skip1) {
                        bio
                    }
                    profile @skip(if: ${'$'}skip2) {
                        bio
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='profile'
                            alias=null
                            arguments={}
                            include=Or(first=VariableFalse(name=skip1, default=null), second=VariableFalse(name=skip2, default=null))
                            children=[
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='bio'
                                    alias=null
                                    arguments={}
                                    include=Or(first=VariableFalse(name=skip1, default=null), second=VariableFalse(name=skip2, default=null))
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `merges children of fields even if one parent has skip and one does not`() {
        // Given
        val schema = """
            type Query {
                user: User
            }
            type User {
                profile: Profile
            }
            type Profile {
                bio: String
                avatar: String
            }
        """.trimIndent()
        val query = """
            query GetUser(${'$'}skip: Boolean!) {
                user {
                    profile @skip(if: ${'$'}skip) {
                        bio
                    }
                    profile {
                        avatar
                    }
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetUser'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='user'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='profile'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='bio'
                                    alias=null
                                    arguments={}
                                    include=VariableFalse(name=skip, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='avatar'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    // ============ Union Output Type Tests ============

    @Test
    fun `parses union output type with inline fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union output type with named fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union with mixed inline and named fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post, Comment]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Comment]
                            fieldName='text'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union with nested fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='profile'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Profile]
                                    fieldName='bio'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union with overlapping fields from inline fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union with typename field`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='__typename'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[User]
                            fieldName='name'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses union with only typename field and no type conditions`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
            query Search {
                search {
                    __typename
                }
            }
        """.trimIndent()

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='Search'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='search'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[User, Post]
                            fieldName='__typename'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    @Test
    fun `parses large union with multiple types using fragments`() {
        // Given
        val schema = """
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
        """.trimIndent()
        val query = """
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

        // When
        val result = parseOperation(
            schema = schema,
            query = query,
        )

        // Then
        assertNotNull(result)

        val expected = """
        NadelOperation(
            operation=Query
            operationName='GetContent'
            topLevelFields=[
                NadelField(
                    objectTypeNames=[Query]
                    fieldName='content'
                    alias=null
                    arguments={}
                    include=True
                    children=[
                        NadelField(
                            objectTypeNames=[Post, Comment, Image, Video]
                            fieldName='id'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Post]
                            fieldName='title'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Comment]
                            fieldName='text'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Image]
                            fieldName='url'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                        NadelField(
                            objectTypeNames=[Video]
                            fieldName='duration'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            ]
        )
        """.trimIndent()

        assertEquals(expected, printDetails(result))
    }

    private val schema = SchemaGenerator.createdMockedSchema(
                """
                    type Query {
                        items: [Item]
                    }

                    interface Item {
                        id: ID
                        name: String
                    }

                    interface Subset implements Item {
                        id: ID
                        name: String
                    }

                    type A implements Item & Subset {
                        id: ID
                        name: String
                    }

                    type B implements Item & Subset {
                        id: ID
                        name: String
                    }

                    type C implements Item {
                        id: ID
                        name: String
                    }
                """.trimIndent(),
            )

            @Test
            fun `unrestricted occurrences prevent narrowing by additional fragments`() {
                // Given
                val query = """
                    {
                        items {
                            id
                            name
                            ... on Subset {
                                id
                                name
                            }
                            ... on Subset {
                                id
                                name
                            }
                        }
                    }
                """.trimIndent()

                // When
                val children = assertNotNull(parseOperation(schema, query, maxFieldCount = 100, maxDepthCount = 10)).topLevelFields.single().children.values.flatten()

                // Then
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals(listOf(false, false), children.map { it.narrowedObjectTypeNames })
                assertEquals(List(2) { setOf("A", "B", "C") }, children.map { it.objectTypeNames })
            }

            @Test
            fun `repeated narrowed condition groups preserve narrowed sibling fields`() {
                // Given
                val query = """
                    {
                        items {
                            ... on Subset {
                                id
                                name
                            }
                            ... on Subset {
                                name
                                id
                            }
                        }
                    }
                """.trimIndent()

                // When
                val children = assertNotNull(parseOperation(schema, query, maxFieldCount = 100, maxDepthCount = 10)).topLevelFields.single().children.values.flatten()

                // Then
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
                assertEquals(List(2) { setOf("A", "B") }, children.map { it.objectTypeNames })
            }

            @Test
            fun `repeated full coverage condition groups preserve false cached answers`() {
                // Given
                val query = """
                    {
                        items {
                            ... on Item {
                                id
                                name
                            }
                            ... on Item {
                                name
                                id
                            }
                        }
                    }
                """.trimIndent()
                val factory = NadelOperationFactory(
                    schema = schema,
                    document = parseDocument(query),
                    operationName = null,
                    maxFieldCount = 100,
                    maxDepthCount = 10,
                    deferSupport = true,
                    cache = null,
                    legacyDeferMerging = false,
                )

                // When
                val first = factory.create()
                val second = factory.create()
                val children = second.topLevelFields.single().children.values.flatten()

                // Then
                assertEquals(first, second)
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals(listOf(false, false), children.map { it.narrowedObjectTypeNames })
                assertEquals(List(2) { setOf("A", "B", "C") }, children.map { it.objectTypeNames })
            }

            @Test
            fun `sibling fragments keep stable type conditions across repeated parses`() {
                // Given
                val query = """
                    {
                        items {
                            ... on Subset {
                                id
                            }
                            ... on C {
                                name
                            }
                        }
                    }
                """.trimIndent()
                val factory = NadelOperationFactory(
                    schema = schema,
                    document = parseDocument(query),
                    operationName = null,
                    maxFieldCount = 100,
                    maxDepthCount = 10,
                    deferSupport = true,
                    cache = null,
                    legacyDeferMerging = false,
                )

                // When
                val first = factory.create()
                val second = factory.create()
                val children = second.topLevelFields.single().children.values.flatten()

                // Then
                assertEquals(first, second)
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals(listOf(setOf("A", "B"), setOf("C")), children.map { it.objectTypeNames })
                assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
            }

            @Test
            fun `named deferred fragments keep their original type scope after visiting siblings`() {
                // Given
                val query = """
                    {
                        items {
                            ...Narrowed @defer(label: "subset")
                            ... on C {
                                name
                            }
                        }
                    }

                    fragment Narrowed on Subset {
                        id
                    }
                """.trimIndent()

                // When
                val children = assertNotNull(parseOperation(schema, query, maxFieldCount = 100, maxDepthCount = 10)).topLevelFields.single().children.values.flatten()
                val deferred = children.first().deferredExecutions.single()

                // Then
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals("subset", deferred.label)
                assertEquals(setOf("A", "B"), deferred.objectTypeConditions.mapTo(LinkedHashSet()) { it.name })
                assertEquals(emptySet(), children.last().deferredExecutions)
            }

            @TestFactory
            fun `inline fragments without a type condition preserve sibling predicates`(): List<DynamicTest> {
                data class TestCase(
                    val name: String,
                    val show: Boolean,
                    val expected: List<String>,
                )

                fun execute(testCase: TestCase) {
                    // Given
                    val query = """
                        query(${'$'}show: Boolean!) {
                            items {
                                ... @include(if: ${'$'}show) {
                                    ... on Subset {
                                        id
                                    }
                                }
                                name
                            }
                        }
                    """.trimIndent()

                    // When
                    val operation = assertNotNull(parseOperation(schema, query, maxFieldCount = 100, maxDepthCount = 10))
                    val fields = operation.makeLegacyExecutable(mapOf("show" to testCase.show), GraphQLContext.getDefault(), Locale.ROOT)
                        .topLevelFields.single().children

                    // Then
                    assertEquals(testCase.expected, fields.map { it.fieldName })
                    assertEquals(listOf("A", "B", "C"), fields.single { it.fieldName == "name" }.objectTypeNames.toList())
                }

                return listOf(
                    TestCase(name = "included fragment", show = true, expected = listOf("id", "name")),
                    TestCase(name = "excluded fragment", show = false, expected = listOf("name")),
                ).map { testCase ->
                    DynamicTest.dynamicTest(testCase.name) {
                        execute(testCase)
                    }
                }
            }

            @Test
            fun `argument definitions stay scoped to their declaring field`() {
                // Given
                val schema = SchemaGenerator.createdMockedSchema(
                    """
                        type Query {
                            a: A
                            b: B
                        }

                        type A {
                            echo(value: Int): String
                        }

                        type B {
                            echo(value: String): String
                        }
                    """.trimIndent(),
                )
                val query = """
        {
            a {
                echo(value: 7)
            }
            b {
                echo(value: "seven")
            }
        }
    """.trimIndent()

                // When
                val fields = assertNotNull(parseOperation(schema, query, maxFieldCount = 100, maxDepthCount = 10)).topLevelFields.map {
                    it.children.values.flatten().single()
                }

                // Then
                assertEquals(listOf(schema.getType("Int"), schema.getType("String")), fields.map { it.arguments.getValue("value").argumentDef.type })
            }

            @Test
            fun `cached possible types remain complete across different intersections`() {
                // Given
                val query = """
                    {
                        items {
                            ... on A {
                                ... on Subset {
                                    id
                                }
                            }
                            ... on B {
                                ... on Subset {
                                    name
                                }
                            }
                        }
                    }
                """.trimIndent()
                val factory = NadelOperationFactory(
                    schema = schema,
                    document = parseDocument(query),
                    operationName = null,
                    maxFieldCount = 100,
                    maxDepthCount = 10,
                    deferSupport = true,
                    cache = null,
                    legacyDeferMerging = false,
                )

                // When
                val first = factory.create()
                val second = factory.create()
                val children = second.topLevelFields.single().children.values.flatten()

                // Then
                assertEquals(first, second)
                assertEquals(listOf("id", "name"), children.map { it.fieldName })
                assertEquals(listOf(setOf("A"), setOf("B")), children.map { it.objectTypeNames })
                assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
            }

    /**
     * Tests ripped from graphql-java's ExecutableNormalizedOperationFactoryTest.groovy
     *
     * Adapted to use Nadel's NadelOperationFactory and printDetails format.
     */
    class GraphQLJavaCasesTest {
        @Test
        fun `interfaces with unions and aliases merge fields across types`() {
            // Given
            val schema = """
                type Query {
                  animal: Animal
                }
                interface Animal {
                  name: String
                  friends: [Friend]
                }

                union Pet = Dog | Cat

                type Friend {
                  name: String
                  isBirdOwner: Boolean
                  isCatOwner: Boolean
                  pets: [Pet]
                }

                type Bird implements Animal {
                  name: String
                  friends: [Friend]
                }

                type Cat implements Animal {
                  name: String
                  friends: [Friend]
                  breed: String
                }

                type Dog implements Animal {
                  name: String
                  breed: String
                  friends: [Friend]
                }
            """.trimIndent()
            val query = """
                {
                  animal {
                    name
                    otherName: name
                    ... on Animal {
                      name
                    }
                    ... on Cat {
                      name
                      friends {
                        ... on Friend {
                          isCatOwner
                          pets {
                            ... on Dog {
                              name
                            }
                          }
                        }
                      }
                    }
                    ... on Bird {
                      friends {
                        isBirdOwner
                      }
                      friends {
                        name
                        pets {
                          ... on Cat {
                            breed
                          }
                        }
                      }
                    }
                    ... on Dog {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Bird, Cat, Dog]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Bird, Cat, Dog]
                                    fieldName='name'
                                    alias='otherName'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Friend]
                                            fieldName='isCatOwner'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Friend]
                                            fieldName='pets'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Dog]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Bird]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Friend]
                                            fieldName='isBirdOwner'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Friend]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Friend]
                                            fieldName='pets'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Cat]
                                                    fieldName='breed'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `nested interfaces with alias and type-specific fragments`() {
            // Given
            val schema = """
                type Query {
                  a: A
                }
                interface A {
                  b: B
                }
                type A1 implements A {
                  b: B
                }
                type A2 implements A {
                  b: B
                }
                interface B {
                  leaf: String
                }
                type B1 implements B {
                  leaf: String
                }
                type B2 implements B {
                  leaf: String
                }
            """.trimIndent()
            val query = """
                {
                  a {
                    ... on A {
                      myAlias: b {
                        leaf
                      }
                    }
                    ... on A1 {
                      b {
                        ... on B1 {
                          leaf
                        }
                        ... on B2 {
                          leaf
                        }
                      }
                    }
                    ... on A1 {
                      b {
                        ... on B1 {
                          leaf
                        }
                      }
                    }
                    ... on A2 {
                      b {
                        ... on B2 {
                          leaf
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='a'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[A1, A2]
                                    fieldName='b'
                                    alias='myAlias'
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[B1, B2]
                                            fieldName='leaf'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[A1]
                                    fieldName='b'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[B1, B2]
                                            fieldName='leaf'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[A2]
                                    fieldName='b'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[B2]
                                            fieldName='leaf'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `redundant inline fragments on nested interfaces are merged`() {
            // Given
            val schema = """
                type Query {
                  a: [A]
                  object: Object
                }
                type Object {
                  someValue: String
                }
                interface A {
                  b: B
                }
                type A1 implements A {
                  b: B
                }
                type A2 implements A {
                  b: B
                }
                interface B {
                  leaf: String
                }
                type B1 implements B {
                  leaf: String
                }
                type B2 implements B {
                  leaf: String
                }
            """.trimIndent()
            val query = """
                {
                  object {
                    someValue
                  }
                  a {
                    ... on A1 {
                      b {
                        ... on B {
                          leaf
                        }
                        ... on B1 {
                          leaf
                        }
                        ... on B2 {
                          ... on B {
                            leaf
                          }
                          leaf
                          leaf
                          ... on B2 {
                            leaf
                          }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='object'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Object]
                                    fieldName='someValue'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='a'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[A1]
                                    fieldName='b'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[B1, B2]
                                            fieldName='leaf'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `test impossible type condition`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                }
                union CatOrDog = Cat | Dog
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      ... on CatOrDog {
                        ... on Cat {
                          name
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='__typename'
                                    alias='__nadel_placeholder'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with unions and __typename`() {
            // Given
            val schema = """
                type Query {
                  pets: [CatOrDog]
                }
                type Cat {
                  catName: String
                }
                type Dog {
                  dogName: String
                }
                union CatOrDog = Cat | Dog
            """.trimIndent()
            val query = """
                {
                  pets {
                    __typename
                    ... on Cat {
                      catName
                    }
                    ... on Dog {
                      dogName
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='__typename'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='catName'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='dogName'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with interface`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  id: ID
                }
                type Cat implements Pet {
                  id: ID
                  catName: String
                }
                type Dog implements Pet {
                  id: ID
                  dogName: String
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    id
                    ... on Cat {
                      catName
                    }
                    ... on Dog {
                      dogName
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='id'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='catName'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='dogName'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `interface field with overlapping inline fragments on implementations`() {
            // Given
            val schema = """
                type Query {
                  a: [A]
                }
                interface A {
                  b: String
                }
                type A1 implements A {
                  b: String
                }
                type A2 implements A {
                  b: String
                  otherField: A
                }
                type A3 implements A {
                  b: String
                }
            """.trimIndent()
            val query = """
                {
                  a {
                    b
                    ... on A1 {
                      b
                    }
                    ... on A2 {
                      b
                      otherField {
                        ... on A2 {
                          b
                        }
                        ... on A3 {
                          b
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='a'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[A1, A2, A3]
                                    fieldName='b'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[A2]
                                    fieldName='otherField'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[A2, A3]
                                            fieldName='b'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `recursive types with inline fragment on concrete type`() {
            // Given
            val schema = """
                type Query {
                  issues: [Issue]
                }

                type Issue {
                  id: ID
                  author: User
                }
                type User {
                  name: String
                  createdIssues: [Issue]
                }
            """.trimIndent()
            val query = """
                {
                  issues {
                    author {
                      name
                      ... on User {
                        createdIssues {
                          id
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='issues'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Issue]
                                    fieldName='author'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[User]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[User]
                                            fieldName='createdIssues'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Issue]
                                                    fieldName='id'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `deeply nested recursive type traversal`() {
            // Given
            val schema = """
                type Query {
                  issues: [Issue]
                }

                type Issue {
                  authors: [User]
                }
                type User {
                  name: String
                  friends: [User]
                }
            """.trimIndent()
            val query = """
                {
                  issues {
                    authors {
                      friends {
                        friends {
                          name
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='issues'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Issue]
                                    fieldName='authors'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[User]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[User]
                                                    fieldName='friends'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[
                                                        NadelField(
                                                            objectTypeNames=[User]
                                                            fieldName='name'
                                                            alias=null
                                                            arguments={}
                                                            include=True
                                                            children=[]
                                                        )
                                                    ]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with fragment definition`() {
            // Given
            val schema = """
                type Query {
                  foo: Foo
                }
                type Foo {
                  subFoo: String
                  moreFoos: Foo
                }
            """.trimIndent()
            val query = """
                {
                  foo {
                    ...fooData
                    moreFoos {
                      ...fooData
                    }
                  }
                }
                fragment fooData on Foo {
                  subFoo
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='foo'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Foo]
                                    fieldName='subFoo'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Foo]
                                    fieldName='moreFoos'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Foo]
                                            fieldName='subFoo'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with fragment and type condition`() {
            // Given
            val schema = """
                type Query {
                  pet(qualifier: String): Pet
                }
                interface Pet {
                  name(nameArg: String): String
                }

                type Dog implements Pet {
                  name(nameArg: String): String
                }

                type Bird implements Pet {
                  name(nameArg: String): String
                }

                type Cat implements Pet {
                  name(nameArg: String): String
                }
            """.trimIndent()
            val query = """
                {
                  pet {
                    name
                    ... on Dog {
                      name
                    }
                    ...CatFrag
                  }
                }

                fragment CatFrag on Cat {
                  name
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pet'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Bird, Cat, Dog]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with fragment and type condition merged together 2`() {
            // Given
            val schema = """
                type Query {
                  pet: Pet
                }
                interface Pet {
                  name: String
                }

                type Dog implements Pet {
                  name: String
                }

                type Bird implements Pet {
                  name: String
                }

                type Cat implements Pet {
                  name: String
                }
            """.trimIndent()
            val query = """
                {
                  pet {
                    name
                    ... on Dog {
                      name
                    }
                    ...CatFrag
                  }
                }

                fragment CatFrag on Cat {
                  name
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pet'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Bird, Cat, Dog]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query with interface in between`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  friends: [Human]
                }
                type Human {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                  friends: [Human]
                }
                type Dog implements Pet {
                  name: String
                  friends: [Human]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    friends {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Human]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `test interface fields with different output types (covariance) on the implementations`() {
            // Given
            val schema = """
                interface Animal {
                  parent: Animal
                  name: String
                }
                type Cat implements Animal {
                  name: String
                  parent: Cat
                }
                type Dog implements Animal {
                  name: String
                  parent: Dog
                  isGoodBoy: Boolean
                }
                type Query {
                  animal: Animal
                }
            """.trimIndent()
            val query = """
                {
                  animal {
                    parent {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='parent'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `__typename in unions get merged`() {
            // Given
            val schema = """
                type Cat {
                  name: String
                }
                type Dog {
                  name: String
                }
                union CatOrDog = Cat | Dog
                type Query {
                  animal: CatOrDog
                }
            """.trimIndent()
            val query = """
                {
                  animal {
                    ... on Cat {
                      __typename
                    }
                    ... on Dog {
                      __typename
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='__typename'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `test union fields with different output types (covariance) on the implementations`() {
            // Given
            val schema = """
                interface Animal {
                  parent: CatOrDog
                  name: String
                }
                type Cat implements Animal {
                  name: String
                  parent: Cat
                }
                type Dog implements Animal {
                  name: String
                  parent: Dog
                  isGoodBoy: Boolean
                }
                union CatOrDog = Cat | Dog
                type Query {
                  animal: Animal
                }
            """.trimIndent()
            val query = """
                {
                  animal {
                    parent {
                      ... on Cat {
                        name
                        __typename
                      }
                      ... on Dog {
                        name
                        __typename
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='parent'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat]
                                            fieldName='__typename'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='parent'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='__typename'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fragment is used multiple times with different parents`() {
            // Given
            val schema = """
                type Query {
                  pet: Pet
                }
                interface Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                }
            """.trimIndent()
            val query = """
                {
                  pet {
                    ... on Dog {
                      ...F
                    }
                    ... on Cat {
                      ...F
                    }
                  }
                }
                fragment F on Pet {
                  name
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pet'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog, Cat]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `same result key but different field`() {
            // Given
            val schema = """
                type Query {
                  pet: Pet
                }
                interface Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                  otherField: String
                }
                type Cat implements Pet {
                  name: String
                }
            """.trimIndent()
            val query = """
                {
                  pet {
                    ... on Dog {
                      name: otherField
                    }
                    ... on Cat {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pet'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='otherField'
                                    alias='name'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `diverged fields`() {
            // Given
            val schema = """
                type Query {
                  pets: Pet
                }
                interface Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                  catValue: Int
                  catFriend(arg: String): CatFriend
                }
                type CatFriend {
                  catFriendName: String
                }
                type Dog implements Pet {
                  name: String
                  dogValue: Float
                  dogFriend: DogFriend
                }
                type DogFriend {
                  dogFriendName: String
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Cat {
                      friend: catFriend(arg: "hello") {
                        catFriendName
                      }
                    }
                    ... on Cat {
                      friend: catFriend(arg: "hello") {
                        catFriendName
                      }
                    }
                    ... on Dog {
                      friend: dogFriend {
                        dogFriendName
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='catFriend'
                                    alias='friend'
                                    arguments={
                                        arg=NadelArgumentStringValue(value=hello)
                                    }
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[CatFriend]
                                            fieldName='catFriendName'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='dogFriend'
                                    alias='friend'
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[DogFriend]
                                            fieldName='dogFriendName'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `diverged fields 2`() {
            // Given
            val schema = """
                type Query {
                  pets: Pet
                }
                interface Pet {
                  name(arg: String): String
                }
                type Cat implements Pet {
                  name(arg: String): String
                }

                type Dog implements Pet {
                  name(arg: String): String
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Cat {
                      name(arg: "foo")
                    }
                    ... on Dog {
                      name(arg: "fooOther")
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias=null
                                    arguments={
                                        arg=NadelArgumentStringValue(value=foo)
                                    }
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='name'
                                    alias=null
                                    arguments={
                                        arg=NadelArgumentStringValue(value=fooOther)
                                    }
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `diverging fields with the same parent type on deeper level`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Pet {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Pet {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      friends {
                        #P1
                        name
                        ... on Dog {
                          breed: dogBreed #F1
                        }
                      }
                    }
                    ... on Cat {
                      friends {
                        #P2
                        catFriendsName: name
                        ... on Dog {
                          breed #F2
                        }
                      }
                    }
                    ... on Pet {
                      friends {
                        name
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='dogBreed'
                                            alias='breed'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias='catFriendsName'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `subselection different with different concrete parents`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Pet {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Pet {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      friends {
                        #P1
                        name
                      }
                    }
                    ... on Cat {
                      friends {
                        otherName: name
                      }
                    }
                    friends {
                      breed
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='name'
                                            alias='otherName'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `diverging non-composite fields`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Pet {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Pet {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      breed: dogBreed
                    }
                    ... on Cat {
                      breed: catBreed
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='dogBreed'
                                    alias='breed'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='catBreed'
                                    alias='breed'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `different children for different Interfaces`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }

                interface Mammal implements Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Turtle implements Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Mammal & Pet {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Mammal & Pet {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Cat {
                      friends {
                        catFriendName: name
                      }
                    }
                    ... on Dog {
                      friends {
                        dogFriendName: name
                      }
                    }
                    ... on Mammal {
                      friends {
                        name
                      }
                    }
                    ... on Pet {
                      friends {
                        breed
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='name'
                                            alias='catFriendName'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='name'
                                            alias='dogFriendName'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Turtle]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog, Turtle]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `diverging fields with Union as parent type`() {
            // Given
            val schema = """
                type Query {
                  pets: [DogOrCat]
                }
                type Dog {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [DogOrCat]
                }
                type Cat {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [DogOrCat]
                }
                union DogOrCat = Dog | Cat
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      friends {
                        #P1
                        ... on Dog {
                          breed: dogBreed #F1
                        }
                      }
                    }
                    ... on Cat {
                      friends {
                        #P2
                        ... on Dog {
                          breed #F2
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='dogBreed'
                                            alias='breed'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='breed'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `equivalent fields on union members are merged`() {
            // Given
            val schema = """
                type Query {
                  pets: [DogOrCat]
                }
                type Dog {
                  name: String
                }
                type Cat {
                  name: String
                }
                union DogOrCat = Dog | Cat
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      name
                    }
                    ... on Cat {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog, Cat]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `union fields which are shared in an interface are merged`() {
            // Given
            val schema = """
                type Query {
                  pets: [DogOrCat]
                }
                interface Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                }
                union DogOrCat = Dog | Cat
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      name
                    }
                    ... on Cat {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog, Cat]
                                    fieldName='name'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fields without a shared declaring interface are merged`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                  breed: String
                }

                type Cat implements Pet {
                  name: String
                  breed: String
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      breed
                    }
                    ... on Cat {
                      breed
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog, Cat]
                                    fieldName='breed'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fields are merged together on multiple level`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name: String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Pet {
                  name: String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Pet {
                  catBreed: String
                  breed: String
                  name: String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      friends {
                        ... on Dog {
                          friends {
                            name
                          }
                        }
                        ... on Cat {
                          friends {
                            name
                          }
                        }
                      }
                    }
                    ... on Cat {
                      friends {
                        ... on Dog {
                          friends {
                            name
                          }
                        }
                        ... on Cat {
                          friends {
                            name
                          }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog, Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog, Cat]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Cat, Dog]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fields are not merged together because of different arguments on deeper level`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  name(arg: String): String
                  breed: String
                  friends: [Pet]
                }
                type Dog implements Pet {
                  name(arg: String): String
                  dogBreed: String
                  breed: String
                  friends: [Pet]
                }
                type Cat implements Pet {
                  catBreed: String
                  breed: String
                  name(arg: String): String
                  friends: [Pet]
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    ... on Dog {
                      friends {
                        ... on Dog {
                          friends {
                            name
                          }
                        }
                        ... on Cat {
                          friends {
                            name
                          }
                        }
                      }
                    }
                    ... on Cat {
                      friends {
                        ... on Dog {
                          friends {
                            name
                          }
                        }
                        ... on Cat {
                          friends {
                            name(arg: "not-be-merged")
                          }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog, Cat]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Cat, Dog]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='friends'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Dog]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Cat, Dog]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Cat, Dog]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={
                                                        arg=NadelArgumentStringValue(value=not-be-merged)
                                                    }
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `skip-include is respected`() {
            // Given
            val schema = """
                type Query {
                  pets: Pet
                }
                interface Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                }
            """.trimIndent()
            val query = """
                query(${'$'}true: Boolean!, ${'$'}false: Boolean!) {
                  pets {
                    ... on Cat {
                      cat_not: name @skip(if: true)
                      cat_not: name @skip(if: ${'$'}true)
                      cat_yes_1: name @include(if: true)
                      cat_yes_2: name @skip(if: ${'$'}false)
                    }
                    ... on Dog @include(if: ${'$'}true) {
                      dog_no: name @include(if: false)
                      dog_no: name @include(if: ${'$'}false)
                      dog_yes_1: name @include(if: ${'$'}true)
                      dog_yes_2: name @skip(if: ${'$'}false)
                    }
                    ... on Pet @skip(if: ${'$'}true) {
                      not: name
                    }
                    ... on Pet @skip(if: ${'$'}false) {
                      pet_name: name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias='cat_not'
                                    arguments={}
                                    include=VariableFalse(name=true, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias='cat_yes_1'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias='cat_yes_2'
                                    arguments={}
                                    include=VariableFalse(name=false, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='name'
                                    alias='dog_no'
                                    arguments={}
                                    include=And(first=VariableTrue(name=true, default=null), second=VariableTrue(name=false, default=null))
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='name'
                                    alias='dog_yes_1'
                                    arguments={}
                                    include=VariableTrue(name=true, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='name'
                                    alias='dog_yes_2'
                                    arguments={}
                                    include=And(first=VariableTrue(name=true, default=null), second=VariableFalse(name=false, default=null))
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='name'
                                    alias='not'
                                    arguments={}
                                    include=VariableFalse(name=true, default=null)
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='name'
                                    alias='pet_name'
                                    arguments={}
                                    include=VariableFalse(name=false, default=null)
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `reused field via fragments`() {
            // Given
            val schema = """
                type Query {
                  pet: Pet
                }
                type Pet {
                  owner: Person
                  emergencyContact: Person
                }
                type Person {
                  name: String
                }
            """.trimIndent()
            val query = """
                {
                  pet {
                    owner {
                      ...personName
                    }
                    emergencyContact {
                      ...personName
                    }
                  }
                }
                fragment personName on Person {
                  name
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pet'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Pet]
                                    fieldName='owner'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Person]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                                NadelField(
                                    objectTypeNames=[Pet]
                                    fieldName='emergencyContact'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Person]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `test interface fields with three different output types (covariance) on the implementations`() {
            // Given
            val schema = """
                interface Animal {
                  parent: Animal
                  name: String
                }
                type Cat implements Animal {
                  name: String
                  parent: Cat
                }
                type Dog implements Animal {
                  name: String
                  parent: Dog
                  isGoodBoy: Boolean
                }
                type Bird implements Animal {
                  name: String
                  parent: Bird
                }
                type Query {
                  animal: Animal
                }
            """.trimIndent()
            val query = """
                {
                  animal {
                    parent {
                      name
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Bird, Cat, Dog]
                                    fieldName='parent'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Bird, Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `covariants with union fields`() {
            // Given
            val schema = """
                type Query {
                  animal: Animal
                }
                interface Animal {
                  parent: DogOrCat
                  name: String
                }
                type Cat implements Animal {
                  name: String
                  parent: Cat
                }
                type Dog implements Animal {
                  name: String
                  parent: Dog
                  isGoodBoy: Boolean
                }
                union DogOrCat = Dog | Cat
            """.trimIndent()
            val query = """
                {
                  animal {
                    parent {
                      __typename
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='animal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='parent'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Cat, Dog]
                                            fieldName='__typename'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Disabled("Nadel's NadelOperationFactory does not support introspection meta-fields")
        @Test
        fun `query with introspection fields`() {
            // Given
            val schema = """
                type Query {
                  foo: String
                }
            """.trimIndent()
            val query = """
                {
                  __typename
                  alias: __typename
                  __schema {
                    queryType {
                      name
                    }
                  }
                  __type(name: "Query") {
                    name
                  }
                  ...F
                }
                fragment F on Query {
                  __typename
                  alias: __typename
                  __schema {
                    queryType {
                      name
                    }
                  }
                  __type(name: "Query") {
                    name
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)
        }

        @Test
        fun `handles mutations`() {
            // Given
            val schema = """
                type Query {
                  animal: Animal
                }

                type Mutation {
                  createAnimal: Query
                }

                type Subscription {
                  subscribeToAnimal: Query
                }

                interface Animal {
                  name: String
                  friends: [Friend]
                }

                union Pet = Dog | Cat

                type Friend {
                  name: String
                  isBirdOwner: Boolean
                  isCatOwner: Boolean
                  pets: [Pet]
                }

                type Bird implements Animal {
                  name: String
                  friends: [Friend]
                }

                type Cat implements Animal {
                  name: String
                  friends: [Friend]
                  breed: String
                }

                type Dog implements Animal {
                  name: String
                  breed: String
                  friends: [Friend]
                }

                schema {
                  query: Query
                  mutation: Mutation
                  subscription: Subscription
                }
            """.trimIndent()
            val query = """
                mutation TestMutation {
                  createAnimal {
                    animal {
                      name
                      otherName: name
                      ... on Cat {
                        name
                        friends {
                          ... on Friend {
                            isCatOwner
                          }
                        }
                      }
                      ... on Bird {
                        friends {
                          isBirdOwner
                        }
                        friends {
                          name
                        }
                      }
                      ... on Dog {
                        name
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Mutation
                    operationName='TestMutation'
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Mutation]
                            fieldName='createAnimal'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Query]
                                    fieldName='animal'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Bird, Cat, Dog]
                                            fieldName='name'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Bird, Cat, Dog]
                                            fieldName='name'
                                            alias='otherName'
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                        NadelField(
                                            objectTypeNames=[Cat]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Friend]
                                                    fieldName='isCatOwner'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                        NadelField(
                                            objectTypeNames=[Bird]
                                            fieldName='friends'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Friend]
                                                    fieldName='isBirdOwner'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                                NadelField(
                                                    objectTypeNames=[Friend]
                                                    fieldName='name'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `normalized arguments`() {
            // Given
            val schema = """
                type Query {
                  dog(id: ID): Dog
                }
                type Dog {
                  name: String
                  search(arg1: Input1, arg2: Input1, arg3: Input1): Boolean
                }
                input Input1 {
                  foo: String
                  input2: Input2
                }
                input Input2 {
                  bar: Int
                }
            """.trimIndent()
            val query = """
                query (${'$'}var1: Input2, ${'$'}var2: Input1) {
                  dog(id: "123") {
                    search(
                      arg1: { foo: "foo", input2: { bar: 123 } }
                      arg2: { foo: "foo", input2: ${'$'}var1 }
                      arg3: ${'$'}var2
                    )
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='dog'
                            alias=null
                            arguments={
                                id=NadelArgumentStringValue(value=123)
                            }
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='search'
                                    alias=null
                                    arguments={
                                        arg1=NadelArgumentObjectValue(fields={
                                            foo=NadelArgumentStringValue(value=foo)
                                            input2=NadelArgumentObjectValue(fields={
                                                bar=NadelArgumentIntValue(value=123)
                                            })
                                        })
                                        arg2=NadelArgumentObjectValue(fields={
                                            foo=NadelArgumentStringValue(value=foo)
                                            input2=NadelArgumentVariableReference(variable=var1, defaultValue=null)
                                        })
                                        arg3=NadelArgumentVariableReference(variable=var2, defaultValue=null)
                                    }
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `arguments with null variable values`() {
            // Given
            val schema = """
                type Query {
                  hello(arg: Arg, otherArg: String = "otherValue"): String
                }
                input Arg {
                  ids: [ID] = ["defaultId"]
                }
            """.trimIndent()
            val query = """
                query nadel_2_MyService_myQuery(${'$'}varIds: [ID], ${'$'}otherVar: String) {
                  hello(
                    arg: { ids: ${'$'}varIds },
                    otherArg: ${'$'}otherVar
                  )
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName='nadel_2_MyService_myQuery'
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='hello'
                            alias=null
                            arguments={
                                arg=NadelArgumentObjectValue(fields={
                                    ids=NadelArgumentVariableReference(variable=varIds, defaultValue=null)
                                })
                                otherArg=NadelArgumentVariableReference(variable=otherVar, defaultValue=null)
                            }
                            include=True
                            children=[]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `normalized arguments with lists`() {
            // Given
            val schema = """
                type Query {
                  search(arg1: [ID!], arg2: [[Input1]], arg3: [Input1]): Boolean
                }
                input Input1 {
                  foo: String
                  input2: Input2
                }
                input Input2 {
                  bar: Int
                }
            """.trimIndent()
            val query = """
                query (${'$'}var1: [Input1], ${'$'}var2: ID!) {
                  search(
                    arg1: ["1", ${'$'}var2]
                    arg2: [[
                        { foo: "foo1", input2: { bar: 123 } },
                        { foo: "foo2", input2: { bar: 456 } }
                    ]]
                    arg3: ${'$'}var1
                  )
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='search'
                            alias=null
                            arguments={
                                arg1=NadelArgumentArrayValue(value=[
                                    NadelArgumentStringValue(value=1)
                                    NadelArgumentVariableReference(variable=var2, defaultValue=null)
                                ])
                                arg2=NadelArgumentArrayValue(value=[
                                    NadelArgumentArrayValue(value=[
                                        NadelArgumentObjectValue(fields={
                                            foo=NadelArgumentStringValue(value=foo1)
                                            input2=NadelArgumentObjectValue(fields={
                                                bar=NadelArgumentIntValue(value=123)
                                            })
                                        })
                                        NadelArgumentObjectValue(fields={
                                            foo=NadelArgumentStringValue(value=foo2)
                                            input2=NadelArgumentObjectValue(fields={
                                                bar=NadelArgumentIntValue(value=456)
                                            })
                                        })
                                    ])
                                ])
                                arg3=NadelArgumentVariableReference(variable=var1, defaultValue=null)
                            }
                            include=True
                            children=[]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `normalized arguments with lists 2`() {
            // Given
            val schema = """
                type Query {
                  search(arg1: [[Input1]], arg2: [[ID!]!]): Boolean
                }
                input Input1 {
                  foo: String
                  input2: Input2
                }
                input Input2 {
                  bar: Int
                }
            """.trimIndent()
            val query = """
                query (${'$'}var1: [Input1], ${'$'}var2: [ID!]!) {
                  search(arg1: [${'$'}var1], arg2: [["1"], ${'$'}var2])
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='search'
                            alias=null
                            arguments={
                                arg1=NadelArgumentArrayValue(value=[
                                    NadelArgumentVariableReference(variable=var1, defaultValue=null)
                                ])
                                arg2=NadelArgumentArrayValue(value=[
                                    NadelArgumentArrayValue(value=[
                                        NadelArgumentStringValue(value=1)
                                    ])
                                    NadelArgumentVariableReference(variable=var2, defaultValue=null)
                                ])
                            }
                            include=True
                            children=[]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `recursive schema with a lot of objects`() {
            // Given
            val schema = """
                type Query {
                  foo: Foo
                }
                type Foo {
                  field: Object_0
                }
                type Object_0 {
                  id: ID
                  field: Object_1
                }
                type Object_1 {
                  id: ID
                  field: Object_2
                }
                type Object_2 {
                  id: ID
                }
            """.trimIndent()
            val query = """
                {
                  foo {
                    field {
                      id
                    }
                  }
                  foo {
                    field {
                      id
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='foo'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Foo]
                                    fieldName='field'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Object_0]
                                            fieldName='id'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `query directives are captured is respected`() {
            // Given
            val schema = """
                directive @fieldDirective(target: String!) on FIELD
                directive @fieldXDirective(target: String!) on FIELD

                type Query {
                  pets: Pet
                }
                interface Pet {
                  name: String
                }
                type Cat implements Pet {
                  name: String
                }
                type Dog implements Pet {
                  name: String
                }
            """.trimIndent()
            val query = """
                query q {
                  pets {
                    ... on Cat {
                      cName: name @fieldDirective(target: "Cat.name")
                    }
                    ... on Dog {
                      dName: name @fieldDirective(target: "Dog.name") @fieldXDirective(target: "Dog.name")
                    }
                    ... on Pet {
                      pName: name @fieldDirective(target: "Pet.name")
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName='q'
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat]
                                    fieldName='name'
                                    alias='cName'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Dog]
                                    fieldName='name'
                                    alias='dName'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='name'
                                    alias='pName'
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `missing argument`() {
            // Given
            val schema = """
                type Query {
                  hello(arg: String): String
                }
            """.trimIndent()
            val query = """
                {
                  hello
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='hello'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `normalized fields map with interfaces`() {
            // Given
            val schema = """
                type Query {
                  pets: [Pet]
                }
                interface Pet {
                  id: ID
                }
                type Cat implements Pet {
                  id: ID
                }
                type Dog implements Pet {
                  id: ID
                }
            """.trimIndent()
            val query = """
                {
                  pets {
                    id
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='pets'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Cat, Dog]
                                    fieldName='id'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `can capture depth and field count`() {
            // Given
            val schema = """
                type Query {
                  foo: Foo
                }

                type Foo {
                  stop: String
                  bar: Bar
                }

                type Bar {
                  stop: String
                  foo: Foo
                }
            """.trimIndent()
            val query = """
                {
                  foo {
                    bar {
                      foo {
                        bar {
                          foo {
                            stop
                            bar {
                              stop
                            }
                          }
                        }
                      }
                    }
                  }
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='foo'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Foo]
                                    fieldName='bar'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[
                                        NadelField(
                                            objectTypeNames=[Bar]
                                            fieldName='foo'
                                            alias=null
                                            arguments={}
                                            include=True
                                            children=[
                                                NadelField(
                                                    objectTypeNames=[Foo]
                                                    fieldName='bar'
                                                    alias=null
                                                    arguments={}
                                                    include=True
                                                    children=[
                                                        NadelField(
                                                            objectTypeNames=[Bar]
                                                            fieldName='foo'
                                                            alias=null
                                                            arguments={}
                                                            include=True
                                                            children=[
                                                                NadelField(
                                                                    objectTypeNames=[Foo]
                                                                    fieldName='stop'
                                                                    alias=null
                                                                    arguments={}
                                                                    include=True
                                                                    children=[]
                                                                )
                                                                NadelField(
                                                                    objectTypeNames=[Foo]
                                                                    fieldName='bar'
                                                                    alias=null
                                                                    arguments={}
                                                                    include=True
                                                                    children=[
                                                                        NadelField(
                                                                            objectTypeNames=[Bar]
                                                                            fieldName='stop'
                                                                            alias=null
                                                                            arguments={}
                                                                            include=True
                                                                            children=[]
                                                                        )
                                                                    ]
                                                                )
                                                            ]
                                                        )
                                                    ]
                                                )
                                            ]
                                        )
                                    ]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fragments used multiple times and directives on it`() {
            // Given
            val schema = """
                type Query {
                  foo: String
                }
            """.trimIndent()
            val query = """
                {
                  ...F1
                  ...F1
                }
                fragment F1 on Query {
                  foo @include(if: true)
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='foo'
                            alias=null
                            arguments={}
                            include=True
                            children=[]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }

        @Test
        fun `fragments used multiple times and directives on it deeper`() {
            // Given
            val schema = """
                type Query {
                  foo: Foo
                }
                type Foo {
                  hello: String
                }
            """.trimIndent()
            val query = """
                {
                  foo {
                    ...F1
                    ...F1
                  }
                }
                fragment F1 on Foo {
                  hello @include(if: true)
                  hello @include(if: true)
                }
            """.trimIndent()

            // When
            val result = parseOperation(
                schema = schema,
                query = query,
            )

            // Then
            assertNotNull(result)

            val expected = """
                NadelOperation(
                    operation=Query
                    operationName=null
                    topLevelFields=[
                        NadelField(
                            objectTypeNames=[Query]
                            fieldName='foo'
                            alias=null
                            arguments={}
                            include=True
                            children=[
                                NadelField(
                                    objectTypeNames=[Foo]
                                    fieldName='hello'
                                    alias=null
                                    arguments={}
                                    include=True
                                    children=[]
                                )
                            ]
                        )
                    ]
                )
            """.trimIndent()

            assertEquals(expected, printDetails(result))
        }
    }
}

private fun parseOperation(
    @Language("GraphQL")
    schema: String,
    @Language("GraphQL")
    query: String,
    operationName: String? = null,
): NadelOperation? {
    return parseOperation(buildSchema(schema), query, operationName)
}

private fun parseOperation(
    schema: GraphQLSchema,
    @Language("GraphQL")
    query: String,
    operationName: String? = null,
    maxFieldCount: Int = 1_000,
    maxDepthCount: Int = 50,
): NadelOperation? {
    val document = parseDocument(query)
    val validationErrors = Validator().validateDocument(schema, document, Locale.getDefault()).map { it.message }
    assertTrue(validationErrors.isEmpty())

    return NadelOperationFactory(
        schema = schema,
        document = document,
        operationName = operationName,
        maxFieldCount = maxFieldCount,
        maxDepthCount = maxDepthCount,
        deferSupport = true,
        cache = null,
        legacyDeferMerging = false,
    ).create()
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

private fun printDetails(operation: NadelOperation): String {
    return buildString {
        appendLine("NadelOperation(")
        appendLine("    operation=${operation.operationKind}")
        appendLine("    operationName=${operation.operationName?.let { "'$it'" } ?: "null"}")
        appendLine("    topLevelFields=[")
        operation.topLevelFields.forEach { field ->
            append(printFieldDetails(field, indentLevel = 2))
        }
        appendLine("    ]")
        append(")")
    }
}

private fun printFieldDetails(field: NadelField, indentLevel: Int): String {
    val indentStr = "    ".repeat(indentLevel)
    val nestedIndentStr = "    ".repeat(indentLevel + 1)

    return buildString {
        appendLine("${indentStr}NadelField(")
        appendLine("${nestedIndentStr}objectTypeNames=${field.objectTypeNames}")
        appendLine("${nestedIndentStr}fieldName='${field.fieldName}'")
        appendLine("${nestedIndentStr}alias=${field.alias?.let { "'$it'" } ?: "null"}")
        appendLine("${nestedIndentStr}arguments=${formatArguments(field.arguments, indentLevel + 1)}")
        appendLine("${nestedIndentStr}include=${field.include}")
        if (field.children.isNotEmpty()) {
            appendLine("${nestedIndentStr}children=[")
            field.children.values.flatten().forEach { child ->
                append(printFieldDetails(child, indentLevel + 2))
            }
            appendLine("${nestedIndentStr}]")
        } else {
            appendLine("${nestedIndentStr}children=[]")
        }
        appendLine("${indentStr})")
    }
}

private fun formatArguments(arguments: Map<String, NadelArgument>, indentLevel: Int): String {
    if (arguments.isEmpty()) {
        return "{}"
    }

    val indent = "    ".repeat(indentLevel)
    val childIndent = "    ".repeat(indentLevel + 1)

    return arguments.entries
        .sortedBy { it.key }
        .joinToString(
            separator = "\n",
            prefix = "{\n",
            postfix = "\n$indent}",
        ) { (_, argument) ->
            "$childIndent${argument.name}=${formatArgumentValue(argument.value, indentLevel + 1)}"
        }
}

private fun formatArgumentValue(value: NadelArgumentValue?, indentLevel: Int): String {
    val indent = "    ".repeat(indentLevel)
    val childIndent = "    ".repeat(indentLevel + 1)

    return when (value) {
        is NadelArgumentVariableReference -> {
            val defaultValue = formatArgumentValue(value.defaultValue, indentLevel)
            "NadelArgumentVariableReference(variable=${value.variableDefinition.name}, defaultValue=$defaultValue)"
        }
        is NadelArgumentArrayValue -> {
            if (value.value.isEmpty()) {
                "NadelArgumentArrayValue(value=[])"
            } else {
                value.value.joinToString(
                    separator = "\n",
                    prefix = "NadelArgumentArrayValue(value=[\n",
                    postfix = "\n$indent])",
                ) { element ->
                    "$childIndent${formatArgumentValue(element, indentLevel + 1)}"
                }
            }
        }
        is NadelArgumentObjectValue -> {
            if (value.fields.isEmpty()) {
                "NadelArgumentObjectValue(fields={})"
            } else {
                value.fields.entries.sortedBy { it.key }.joinToString(
                    separator = "\n",
                    prefix = "NadelArgumentObjectValue(fields={\n",
                    postfix = "\n$indent})",
                ) { (name, fieldValue) ->
                    "$childIndent$name=${formatArgumentValue(fieldValue, indentLevel + 1)}"
                }
            }
        }
        else -> value.toString()
    }
}
