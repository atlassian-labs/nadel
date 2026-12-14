package graphql.nadel.query

import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.engine.util.toAst
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLTypeUtil

internal class NadelVariableAccumulator {
    val definitions = mutableListOf<VariableDefinition>()

    val values = mutableMapOf<String, Any?>()

    private val references = mutableMapOf<VariableKey, VariableReference>()

    fun accumulate(
        path: List<String>,
        argument: GraphQLArgument,
        value: Any?,
    ): VariableReference {
        val key = VariableKey(path, argument.name, GraphQLTypeUtil.simplePrint(argument.type), value)
        return references.getOrPut(key) {
            val varName = "v${definitions.size}"
            definitions.add(VariableDefinition(varName, argument.type.toAst()))
            values[varName] = value
            VariableReference(varName)
        }
    }

    private data class VariableKey(
        val path: List<String>,
        val argumentName: String,
        val typeName: String,
        val value: Any?,
    )
}
