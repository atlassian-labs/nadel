package graphql.nadel.query.argument

import graphql.nadel.engine.util.structuralHashCode
import graphql.nadel.engine.util.structurallyEquals
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLInputType
import graphql.schema.InputValueWithState

/**
 * Retains the original argument while comparing definitions by name and structural type instead of object identity.
 */
class NadelArgumentDefinition(
    val value: GraphQLArgument,
) {
    val name: String
        get() = value.name
    val type: GraphQLInputType
        get() = value.type
    val defaultValue: InputValueWithState
        get() = value.argumentDefaultValue

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other !is NadelArgumentDefinition) {
            return false
        }

        return name == other.name && structurallyEquals(type, other.type)
    }

    override fun hashCode(): Int {
        return 31 * name.hashCode() + structuralHashCode(type)
    }
}
