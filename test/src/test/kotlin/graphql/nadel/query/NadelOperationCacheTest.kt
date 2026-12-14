package graphql.nadel.query

import graphql.GraphQL
import graphql.incremental.IncrementalExecutionResult
import graphql.nadel.Nadel
import graphql.nadel.NadelExecutionHints
import graphql.nadel.NadelExecutionInput
import graphql.nadel.ServiceExecution
import graphql.nadel.ServiceExecutionParameters
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.instrumentation.NadelInstrumentation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationIsTimingEnabledParameters
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.ChildStep.Companion.DocumentCompilation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.ChildStep.Companion.OperationCompilation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.RootStep
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.Step
import graphql.nadel.tests.next.GraphQLServiceExecution
import graphql.nadel.tests.next.combineExecutionResults
import graphql.schema.idl.RuntimeWiring
import graphql.schema.idl.SchemaGenerator
import graphql.schema.idl.SchemaParser
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.future.await
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class NadelOperationCacheTest {
    @Test
    fun `query content is reused across fresh parses and different variables`() = runTest {
        // Given
        val firstQuery = query.toCharArray().concatToString()
        val secondQuery = query.toCharArray().concatToString()
        assertEquals(firstQuery, secondQuery)
        assertNotSame(firstQuery, secondQuery)

        // When
        val first = nadel.execute(input(query = firstQuery, legacyDeferMerging = false)).await()
        val cachedOperation = caches[1].operations.values.single()
        val second = nadel.execute(
            input(query = secondQuery, variables = mapOf("value" to "second", "includeExtra" to true), legacyDeferMerging = false),
        ).await()

        // Then
        assertEquals(emptyList(), first.errors)
        assertEquals(emptyList(), second.errors)
        assertEquals(mapOf("echo" to mapOf("value" to "first")), first.getData<JsonMap>())
        assertEquals(
            mapOf("echo" to mapOf("value" to "second", "extra" to "extra-second")),
            second.getData<JsonMap>(),
        )
        assertSame(cachedOperation, caches[1].operations.values.single())
        assertEquals(listOf(0, 1), caches.map { it.misses.get() })
        assertEquals(1, timedSteps.count { it == RootStep.OperationParsing })
        assertEquals(2, timedSteps.count { it == RootStep.OperationBuilding })
        assertEquals(
            listOf(mapOf("v0" to "first"), mapOf("v0" to "second")),
            serviceExecutions.map { it.variables },
        )
        assertEquals(mapOf("conditions" to 2, "possibleTypes" to 2, "narrowing" to 2), cacheCreations.groupingBy { it }.eachCount())
    }

    @Test
    fun `different query content has separate cache entries`() = runTest {
        // Given
        val differentQuery = """
            query Echo(${'$'}value: String!) {
                renamed: echo(value: ${'$'}value) {
                    value
                }
            }
        """.trimIndent()

        // When
        val first = nadel.execute(input(legacyDeferMerging = false)).await()
        val second = nadel.execute(input(query = differentQuery, legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), first.errors)
        assertEquals(emptyList(), second.errors)
        assertEquals(mapOf("echo" to mapOf("value" to "first")), first.getData<JsonMap>())
        assertEquals(mapOf("renamed" to mapOf("value" to "first")), second.getData<JsonMap>())
        assertEquals(listOf(0, 2), caches.map { it.misses.get() })
    }

    @Test
    fun `operation names have separate cache entries`() = runTest {
        // Given
        val multipleOperations = """
            query First(${'$'}value: String!) {
                echo(value: ${'$'}value) {
                    value
                }
            }
            query Second(${'$'}value: String!) {
                echo(value: ${'$'}value) {
                    value
                    extra
                }
            }
        """.trimIndent()

        // When
        val first = nadel.execute(input(query = multipleOperations, operationName = "First", legacyDeferMerging = false)).await()
        val second = nadel.execute(input(query = multipleOperations, operationName = "Second", legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), first.errors)
        assertEquals(emptyList(), second.errors)
        assertEquals(mapOf("echo" to mapOf("value" to "first")), first.getData<JsonMap>())
        assertEquals(
            mapOf("echo" to mapOf("value" to "first", "extra" to "extra-first")),
            second.getData<JsonMap>(),
        )
        assertEquals(listOf(0, 2), caches.map { it.misses.get() })
    }

    @Test
    fun `engine and query schemas have separate caches`() = runTest {
        // When
        val queryResult = nadel.execute(input(legacyDeferMerging = false)).await()
        val engineResult = nadel.execute(input(executeOnEngineSchema = true, legacyDeferMerging = false)).await()
        val repeatedQueryResult = nadel.execute(input(legacyDeferMerging = false)).await()
        val repeatedEngineResult = nadel.execute(input(executeOnEngineSchema = true, legacyDeferMerging = false)).await()

        // Then
        listOf(queryResult, engineResult, repeatedQueryResult, repeatedEngineResult).forEach { result ->
            assertEquals(emptyList(), result.errors)
            assertEquals(mapOf("echo" to mapOf("value" to "first")), result.getData<JsonMap>())
        }
        assertEquals(2, caches.size)
        assertNotSame(caches[0], caches[1])
        assertEquals(listOf(1, 1), caches.map { it.misses.get() })
        assertNotSame(
            caches[0].operations.values.single(),
            caches[1].operations.values.single(),
        )
    }

    @Test
    fun `defer support has separate cache entries`() = runTest {
        // Given
        val deferredQuery = """
            query Echo(${'$'}value: String!) {
                echo(value: ${'$'}value) {
                    value
                    ... @defer(label: "extra") {
                        extra
                    }
                }
            }
        """.trimIndent()

        // When
        val deferred = nadel.execute(input(query = deferredQuery, deferSupport = true, legacyDeferMerging = false)).await()
        val incremental = assertIs<IncrementalExecutionResult>(deferred)
        val partials = incremental.incrementalItemPublisher.asFlow().toList()
        val nonDeferred = nadel.execute(input(query = deferredQuery, legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), deferred.errors)
        assertEquals(emptyList(), nonDeferred.errors)
        assertFalse(nonDeferred is IncrementalExecutionResult)
        val expectedData = mapOf("echo" to mapOf("value" to "first", "extra" to "extra-first"))
        assertEquals(
            expectedData,
            combineExecutionResults(deferred.toSpecification(), partials.map { it.toSpecification() })["data"],
        )
        assertEquals(expectedData, nonDeferred.getData<JsonMap>())
        assertEquals(listOf(0, 2), caches.map { it.misses.get() })
    }

    @Deprecated("Legacy defer compatibility coverage")
    @Test
    fun `legacy defer merging has separate cache entries`() = runTest {
        // Given
        val deferredQuery = """
            {
                echo(value: "first") { value }
                ... @defer(label: "extra") {
                    echo(value: "first") { extra }
                }
            }
        """.trimIndent()

        // When
        val results = listOf(false, true, false).map { legacyDeferMerging ->
            val result = nadel.execute(
                input(
                    query = deferredQuery,
                    variables = emptyMap(),
                    deferSupport = true,
                    legacyDeferMerging = legacyDeferMerging,
                ),
            ).await()
            val partials = if (result is IncrementalExecutionResult) {
                result.incrementalItemPublisher.asFlow().toList()
            } else {
                emptyList()
            }
            result.errors to combineExecutionResults(result.toSpecification(), partials.map { it.toSpecification() })["data"]
        }

        // Then
        val expectedData = mapOf("echo" to mapOf("value" to "first", "extra" to "extra-first"))
        results.forEach { (errors, data) ->
            assertEquals(emptyList(), errors)
            assertEquals(expectedData, data)
        }
        assertEquals(listOf(0, 2), caches.map { it.misses.get() })
        assertEquals(listOf(1, 2), caches[1].operations.values.map { it.topLevelFields.size }.sorted())
        assertEquals(2, timedSteps.count { it == RootStep.OperationParsing })
        assertEquals(3, timedSteps.count { it == RootStep.OperationBuilding })
    }

    @Test
    fun `Nadel instances create their own caches`() = runTest {
        // Given
        val secondNadel = makeNadel()

        try {
            // When
            val first = nadel.execute(input(legacyDeferMerging = false)).await()
            val second = secondNadel.execute(input(legacyDeferMerging = false)).await()

            // Then
            assertEquals(emptyList(), first.errors)
            assertEquals(emptyList(), second.errors)
            assertEquals(4, caches.size)
            assertNotSame(caches[0], caches[2])
            assertNotSame(caches[1], caches[3])
            assertEquals(listOf(0, 1, 0, 1), caches.map { it.misses.get() })
        } finally {
            secondNadel.close()
        }
    }

    @Test
    fun `the legacy factory does not use operation caches`() = runTest {
        // When
        val result = nadel.execute(input(newQueryFactory = false, legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), result.errors)
        assertEquals(mapOf("echo" to mapOf("value" to "first")), result.getData<JsonMap>())
        assertEquals(listOf(0, 0), caches.map { it.misses.get() })
        assertEquals(mapOf("v0" to "first"), serviceExecutions.single().variables)
    }

    @Test
    fun `concurrent requests reuse the operation with independent variables`() = runTest {
        // Given
        val values = listOf("first", "second", "third")

        // When
        val requests = values.map { value ->
            nadel.execute(input(variables = mapOf("value" to value), legacyDeferMerging = false))
        }
        val results = requests.map { it.await() }

        // Then
        results.forEach { result ->
            assertEquals(emptyList(), result.errors)
        }
        assertEquals(
            values.map { value -> mapOf("echo" to mapOf("value" to value)) },
            results.map { it.getData<JsonMap>() },
        )
        assertEquals(listOf(0, 1), caches.map { it.misses.get() })
    }

    @Test
    fun `new factory timings are emitted when instrumentation timing is disabled`() = runTest {
        // Given
        isTimingEnabled = false

        // When
        val first = nadel.execute(input(legacyDeferMerging = false)).await()
        val second = nadel.execute(input(legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), first.errors)
        assertEquals(emptyList(), second.errors)
        assertEquals(
            listOf(
                RootStep.OperationParsing,
                RootStep.OperationBuilding,
                OperationCompilation,
                RootStep.OperationBuilding,
                OperationCompilation,
            ),
            timedSteps.toList(),
        )
        assertEquals("ServiceExecution.OperationCompilation", OperationCompilation.getFullName())
    }

    @Test
    fun `legacy factory timings are emitted when instrumentation timing is disabled`() = runTest {
        // Given
        isTimingEnabled = false

        // When
        val result = nadel.execute(input(newQueryFactory = false, legacyDeferMerging = false)).await()

        // Then
        assertEquals(emptyList(), result.errors)
        assertEquals(
            listOf(RootStep.ExecutableOperationParsing, DocumentCompilation),
            timedSteps.toList(),
        )
    }

    private val serviceExecutions = ConcurrentLinkedQueue<ServiceExecutionParameters>()
    private val cacheCreations = ConcurrentLinkedQueue<String>()
    private val cacheFactory = object : NadelOperationFactoryCache.Factory {
        override fun <K : Any, V : Any> createObjectTypeConditionsCache(): MutableMap<K, V> {
            cacheCreations.add("conditions")
            return ConcurrentHashMap()
        }

        override fun <K : Any, V : Any> createPossibleObjectTypesCache(): MutableMap<K, V> {
            cacheCreations.add("possibleTypes")
            return ConcurrentHashMap()
        }

        override fun <K : Any, V : Any> createNarrowingResultCache(): MutableMap<K, V> {
            cacheCreations.add("narrowing")
            return ConcurrentHashMap()
        }
    }
    private val caches = mutableListOf<TestOperationCache>()
    private val timedSteps = ConcurrentLinkedQueue<Step>()
    private var isTimingEnabled = true
    private val nadel = makeNadel()

    @AfterEach
    fun tearDown() {
        nadel.close()
    }

    private fun makeNadel(): Nadel {
        val schema = """
            directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT

            type Query {
                echo(value: String!): Echo!
            }

            type Echo {
                value: String!
                extra: String!
            }
        """.trimIndent()
        val wiring = RuntimeWiring.newRuntimeWiring()
            .type("Query") { type ->
                type.dataFetcher("echo") { env ->
                    val value = env.getArgument<String>("value")!!
                    mapOf("value" to value, "extra" to "extra-$value")
                }
            }
            .build()
        val underlyingSchema = SchemaGenerator().makeExecutableSchema(SchemaParser().parse(schema), wiring)
        val service = GraphQLServiceExecution("echo", GraphQL.newGraphQL(underlyingSchema).build())
        return Nadel.newNadel()
            .overallSchema("echo", schema)
            .underlyingSchema("echo", schema)
            .serviceExecutionFactory {
                ServiceExecution { parameters ->
                    serviceExecutions.add(parameters)
                    service.execute(parameters)
                }
            }
            .operationFactoryCacheFactory(cacheFactory)
            .operationCacheFactory { TestOperationCache().also(caches::add) }
            .instrumentation(
                object : NadelInstrumentation {
                    override fun isTimingEnabled(params: NadelInstrumentationIsTimingEnabledParameters): Boolean {
                        return isTimingEnabled
                    }

                    override fun onStepTimed(parameters: NadelInstrumentationTimingParameters) {
                        timedSteps.add(parameters.step)
                    }
                },
            )
            .build()
    }

    private class TestOperationCache : NadelOperationCache {
        val operations = ConcurrentHashMap<NadelOperationCache.Key, NadelOperation>()
        val misses = AtomicInteger()

        override fun getOperation(
            key: NadelOperationCache.Key,
            onCacheMiss: (NadelOperationCache.Key) -> NadelOperation,
        ): NadelOperation {
            return operations.computeIfAbsent(key) {
                misses.incrementAndGet()
                onCacheMiss(it)
            }
        }
    }

    private val query = """
        query Echo(${'$'}value: String!, ${'$'}includeExtra: Boolean! = false) {
            echo(value: ${'$'}value) {
                value
                extra @include(if: ${'$'}includeExtra)
            }
        }
    """.trimIndent()

    private fun input(
        query: String = this.query,
        variables: JsonMap = mapOf("value" to "first"),
        operationName: String? = null,
        executeOnEngineSchema: Boolean = false,
        deferSupport: Boolean = false,
        newQueryFactory: Boolean = true,
        legacyDeferMerging: Boolean,
    ): NadelExecutionInput {
        return NadelExecutionInput.newNadelExecutionInput()
            .query(query)
            .variables(variables)
            .operationName(operationName)
            .executionHints(
                NadelExecutionHints.newHints()
                    .newQueryFactory { newQueryFactory }
                    .executeOnEngineSchema { executeOnEngineSchema }
                    .deferSupport { deferSupport }
                    .legacyDeferMerging { legacyDeferMerging }
                    .build(),
            )
            .build()
    }
}
