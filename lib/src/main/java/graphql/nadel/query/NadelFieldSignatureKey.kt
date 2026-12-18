package graphql.nadel.query

import graphql.language.Field
import graphql.language.VariableDefinition
import graphql.nadel.engine.util.getField
import graphql.nadel.query.argument.NadelArgument
import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLSchema

/**
 * Used to group fields together based on field signature.
 *
 * This is done for a first pass to merge fields together.
 */
internal data class NadelFieldSignatureKey(
    val objectTypeName: String,
    val alias: String?,
    val fieldName: String,
    val arguments: Map<String, NadelArgument>,
    val deferExecution: NadelDeferExecution?,
) {
    private val hash = calculateHashCode()

    override fun hashCode(): Int {
        return hash
    }

    private fun calculateHashCode(): Int {
        var result = objectTypeName.hashCode()
        result = 31 * result + alias.hashCode()
        result = 31 * result + fieldName.hashCode()
        result = 31 * result + arguments.hashCode()
        result = 31 * result + deferExecution.hashCode()
        return result
    }

    companion object {
        fun from(
            schema: GraphQLSchema,
            objectTypeCondition: GraphQLObjectType,
            field: Field,
            variableDefinitions: Map<String, VariableDefinition>,
            deferExecution: NadelDeferExecution?,
        ): NadelFieldSignatureKey {
            val fieldName = field.name
            val arguments = if (field.arguments.isEmpty()) {
                emptyMap()
            } else {
                val fieldDef = schema.getField(objectTypeCondition, fieldName)!!
                field.arguments.associate {
                    val argDef = fieldDef.getArgument(it.name)!!
                    it.name to NadelArgument.from(it, argDef, variableDefinitions)
                }
            }

            return NadelFieldSignatureKey(
                objectTypeName = objectTypeCondition.name,
                alias = field.alias.takeUnless { it == fieldName },
                fieldName = fieldName,
                arguments = arguments,
                deferExecution = deferExecution,
            )
        }
    }
}
