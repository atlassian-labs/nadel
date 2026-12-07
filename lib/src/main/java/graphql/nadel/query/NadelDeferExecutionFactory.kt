package graphql.nadel.query

import graphql.language.Directive
import graphql.language.StringValue
import graphql.language.VariableDefinition
import graphql.schema.GraphQLObjectType
import java.util.IdentityHashMap

internal class NadelDeferExecutionFactory(
    private val variableDefinitions: Map<String, VariableDefinition>,
) {
    private val cache = IdentityHashMap<NadelDeferExecution?, MutableMap<Directive, NadelDeferExecution>>()

    fun create(
        directive: Directive,
        objectTypeConditions: Collection<GraphQLObjectType>,
        parent: NadelDeferExecution?,
    ): NadelDeferExecution {
        val executions = cache.getOrPut(parent) {
            IdentityHashMap()
        }

        val cachedExecution = executions[directive]
        if (cachedExecution != null) {
            cachedExecution.objectTypeConditions.addAll(objectTypeConditions)
            return cachedExecution
        }

        val label = (directive.getArgument("label")?.value as StringValue?)?.value

        val includeDependsOn = directive.getArgument("if")?.let { ifArgument ->
            NadelIncludeDependsOn.from(
                value = ifArgument.value,
                truthy = true,
                variableDefinitions = variableDefinitions,
            )
        }

        return NadelDeferExecution(
            label = label,
            objectTypeConditions = objectTypeConditions.toMutableSet(),
            includeDependsOn = includeDependsOn ?: NadelIncludeDependsOn.True,
            parent = parent,
        ).also {
            executions[directive] = it
        }
    }
}
