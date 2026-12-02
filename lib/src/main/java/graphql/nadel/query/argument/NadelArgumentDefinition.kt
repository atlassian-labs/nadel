package graphql.nadel.query.argument

import graphql.nadel.engine.util.whenType
import graphql.schema.GraphQLArgument
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLType
import graphql.schema.GraphQLUnmodifiedType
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

    private fun equals(first: GraphQLType, second: GraphQLType): Boolean {
        if (first === second) {
            return true
        }

        return first.whenType(
            listType = {
                second is GraphQLList && equals(it.wrappedType, second.wrappedType)
            },
            nonNull = {
                second is GraphQLNonNull && equals(it.wrappedType, second.wrappedType)
            },
            unmodifiedType = {
                second is GraphQLUnmodifiedType && it.name == second.name
            },
        )
    }

    private fun hashCode(type: GraphQLType): Int {
        return type.whenType(
            listType = {
                31 * hashCode(it.wrappedType) + '['.code
            },
            nonNull = {
                31 * hashCode(it.wrappedType) + '!'.code
            },
            unmodifiedType = {
                it.name.hashCode()
            },
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other !is NadelArgumentDefinition) {
            return false
        }

        return name == other.name && equals(type, other.type)
    }

    override fun hashCode(): Int {
        return 31 * name.hashCode() + hashCode(type)
    }
}
