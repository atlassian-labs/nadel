package graphql.nadel.tests.next

import com.fasterxml.jackson.module.kotlin.convertValue
import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.incremental.IncrementalExecutionResult
import graphql.incremental.IncrementalExecutionResultImpl
import graphql.nadel.NadelExecutionInput
import graphql.nadel.NadelIncrementalServiceExecutionResult
import graphql.nadel.NadelServiceExecutionResultImpl
import graphql.nadel.ServiceExecutionResult
import graphql.language.AstPrinter
import graphql.language.AstSorter
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.tests.jsonObjectMapper
import graphql.parser.Parser
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.asPublisher
import java.util.Collections

class TestExecutionCapture {
    private val _calls = synchronizedMutableListOf<Call>()
    val calls: List<Call>
        get() = _calls

    var executionInput: NadelExecutionInput? = null
        private set

    var result: ExecutionResult? = null
        private set

    private val _delayedResults = synchronizedMutableListOf<DelayedIncrementalPartialResult>()
    val delayedResults: List<DelayedIncrementalPartialResult>
        get() = _delayedResults

    data class Call(
        val service: String,
        val query: String,
        val variables: JsonMap,
        val result: JsonMap,
        val delayedResults: List<JsonMap>,
    )

    fun capture(
        service: String,
        query: String,
        variables: JsonMap,
        result: ExecutionResult,
    ): ExecutionResult {
        val delayedResults = captureCall(service, query, variables, deepClone(result))

        return spyOnIncrementalResults(result) {
            delayedResults.add(deepClone(it))
        }
    }

    fun capture(
        service: String,
        query: String,
        variables: JsonMap,
        result: ServiceExecutionResult,
    ): ServiceExecutionResult {
        val delayedResults = captureCall(service, query, variables, jsonObjectMapper.convertValue(result.toSpecification()))

        return when (result) {
            is NadelServiceExecutionResultImpl -> result
            is NadelIncrementalServiceExecutionResult -> result.copy(
                incrementalItemPublisher = result.incrementalItemPublisher
                    .asFlow()
                    .onEach {
                        delayedResults.add(deepClone(it))
                    }
                    .asPublisher(),
            )
        }
    }

    private fun captureCall(
        service: String,
        query: String,
        variables: JsonMap,
        result: JsonMap,
    ): MutableList<JsonMap> {
        val delayedResults = synchronizedMutableListOf<JsonMap>()

        val canonicalQuery = AstPrinter.printAst(
            AstSorter().sort(
                Parser().parseDocument(query)
            ),
        )

        _calls.add(
            Call(
                service = service,
                query = canonicalQuery,
                variables = variables,
                result = result,
                delayedResults = delayedResults,
            ),
        )

        return delayedResults
    }

    fun capture(executionInput: NadelExecutionInput, result: ExecutionResult): ExecutionResult {
        this.executionInput = executionInput
        return capture(result)
    }

    fun capture(result: ExecutionResult): ExecutionResult {
        this.result = result
        return spyOnIncrementalResults(result) {
            _delayedResults.add(it)
        }
    }

    private fun spyOnIncrementalResults(
        result: ExecutionResult,
        onDelayedResult: (DelayedIncrementalPartialResult) -> Unit,
    ): ExecutionResult {
        return if (result is IncrementalExecutionResult) {
            IncrementalExecutionResultImpl.fromExecutionResult(result)
                // Must be supplied 1-1 as fromExecutionResult only copies from basic ExecutionResult
                .incremental(result.incremental)
                // Spy on incremental publisher and capture the subsequent calls
                .incrementalItemPublisher(
                    result.incrementalItemPublisher
                        .asFlow()
                        .onEach {
                            onDelayedResult(it)
                        }
                        .asPublisher()
                )
                .build()
        } else {
            result
        }
    }

    /**
     * The issue is that Nadel manipulates the underlying service response.
     * We need to capture the original response before that happens.
     */
    private fun deepClone(result: ExecutionResult): JsonMap {
        return jsonObjectMapper.convertValue(result.toSpecification()!!)
    }

    private fun deepClone(result: DelayedIncrementalPartialResult): JsonMap {
        return jsonObjectMapper.convertValue(result.toSpecification()!!)
    }

    /**
     * Overrides the default one to mark it as deprecated because you probably
     * want the synchronized one anyway.
     */
    @Deprecated(
        message = "Use the synchronized version",
        replaceWith = ReplaceWith("synchronizedMutableListOf<T>(*elements)"),
    )
    private fun <T> mutableListOf(vararg elements: T): MutableList<T> {
        return kotlin.collections.mutableListOf(*elements)
    }

    private fun <T> synchronizedMutableListOf(vararg elements: T): MutableList<T> {
        return Collections.synchronizedList(kotlin.collections.mutableListOf(*elements))
    }
}

internal fun ServiceExecutionResult.toSpecification(): JsonMap {
    val specification = linkedMapOf<String, Any?>("data" to data)
    if (errors.isNotEmpty()) {
        specification["errors"] = errors
    }
    if (extensions.isNotEmpty()) {
        specification["extensions"] = extensions
    }
    if (this is NadelIncrementalServiceExecutionResult) {
        specification["hasNext"] = hasNext
        incremental?.let { incremental ->
            specification["incremental"] = incremental.map {
                it.toSpecification()
            }
        }
    }
    return specification
}
