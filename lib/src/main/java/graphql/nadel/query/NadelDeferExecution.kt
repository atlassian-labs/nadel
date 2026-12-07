package graphql.nadel.query

import graphql.nadel.engine.util.JsonMap
import graphql.normalized.incremental.NormalizedDeferredExecution
import graphql.schema.GraphQLObjectType

class NadelDeferExecution(
    val label: String?,
    val objectTypeConditions: MutableSet<GraphQLObjectType>,
    val includeDependsOn: NadelIncludeDependsOn,
    val parent: NadelDeferExecution? = null,
) {
    private val executable = NormalizedDeferredExecution(label, objectTypeConditions)

    fun makeExecutable(variables: JsonMap): NormalizedDeferredExecution? {
        return if (includeDependsOn.evaluate(variables)) {
            executable
        } else {
            parent?.makeExecutable(variables)
        }
    }
}
