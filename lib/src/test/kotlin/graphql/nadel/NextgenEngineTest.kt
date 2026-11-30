package graphql.nadel

import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.engine.NadelServiceExecutionContext
import graphql.nadel.engine.blueprint.NadelOverallExecutionBlueprint
import graphql.nadel.engine.transform.NadelTransformServiceExecutionContext
import graphql.nadel.engine.transform.result.json.JsonNodes
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.test.NadelTransformAdapter
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals

class NextgenEngineTest {
    @Test
      fun `executeService preserves empty data before result transformation`() {
        val schema = "type Query { hello: String }"
        val serviceResult = NadelServiceExecutionResultImpl(
            errors = mutableListOf(mutableMapOf("message" to "Service unavailable")),
        )
        var dataBeforeResultTransformation: JsonMap? = null
        val captureResult = object : NadelTransformAdapter {
            override suspend fun onComplete(
                executionContext: NadelExecutionContext,
                serviceExecutionContext: NadelServiceExecutionContext,
                executionBlueprint: NadelOverallExecutionBlueprint,
                service: Service,
                result: ServiceExecutionResult,
                nodes: JsonNodes,
                transformServiceExecutionContext: NadelTransformServiceExecutionContext?,
            ) {
                // The result merger fills missing fields later, masking changes to service data.
                dataBeforeResultTransformation = result.data.toMap()
            }
        }
        val nadel = Nadel.newNadel()
            .overallSchema("service", schema)
            .underlyingSchema("service", schema)
            .serviceExecutionFactory {
                ServiceExecution { CompletableFuture.completedFuture(serviceResult) }
            }
            .transforms(listOf(captureResult))
            .build()

        try {
            val result = nadel.execute(
                NadelExecutionInput.newNadelExecutionInput()
                    .query("{ alias: hello }")
                    .build(),
            ).join()

            assertEquals(emptyMap(), dataBeforeResultTransformation)
            assertEquals(listOf("Service unavailable"), result.errors.map { it.message })
            assertEquals(mapOf("alias" to null), result.getData<JsonMap>())
        } finally {
            nadel.close()
        }
    }
}
