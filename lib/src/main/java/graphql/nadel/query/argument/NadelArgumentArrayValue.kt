package graphql.nadel.query.argument

import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.language.ArrayValue as LangArrayValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.unwrapNonNull
import graphql.nadel.engine.util.unwrapOne
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNonNull

data class NadelArgumentArrayValue(
    val value: List<NadelArgumentValue>,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangArrayValue(value.map { element ->
            element.toValue(variables)
        })
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        val elementType = (type.unwrapNonNull() as GraphQLList).unwrapOne() as GraphQLInputType

        return value.map { element ->
            val elementValue = element.makeExecutableValueWithListCoercion(variables, elementType)
            if (element !is NadelArgumentVariableReference && elementValue == null && elementType is GraphQLNonNull) {
                throw NonNullableValueCoercedAsNullException(elementType)
            }
            elementValue
        }
    }
}
