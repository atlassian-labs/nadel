package graphql.nadel.query

import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.engine.util.structuralHashCode
import graphql.nadel.engine.util.structurallyEquals
import graphql.nadel.engine.util.toAst
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLInputType

internal class NadelVariableAccumulator {
    val definitions = mutableListOf<VariableDefinition>()

    val values = mutableMapOf<String, Any?>()

    private val references = mutableMapOf<VariableKey, VariableReference>()

    fun accumulate(
        path: List<String>,
        argument: GraphQLArgument,
        value: Any?,
    ): VariableReference {
        val key = VariableKey(path, argument.name, argument.type, value)
        return references.getOrPut(key) {
            val varName = "v${definitions.size}"
            definitions.add(VariableDefinition(varName, argument.type.toAst()))
            values[varName] = value
            VariableReference(varName)
        }
    }

    private class VariableKey(
        val path: List<String>,
        val argumentName: String,
        val type: GraphQLInputType,
        val value: Any?,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) {
                return true
            }
            if (other !is VariableKey) {
                return false
            }

            return path == other.path
                && argumentName == other.argumentName
                && structurallyEquals(type, other.type)
                && value == other.value
        }

        override fun hashCode(): Int {
            var result = path.hashCode()
            result = 31 * result + argumentName.hashCode()
            result = 31 * result + structuralHashCode(type)
            result = 31 * result + value.hashCode()
            return result
        }
    }
}
