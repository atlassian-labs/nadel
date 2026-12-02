package graphql.nadel.query.argument

import graphql.language.BooleanValue as LangBooleanValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.schema.GraphQLInputType

data class NadelArgumentBooleanValue(
    val value: Boolean,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangBooleanValue(value)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return toValue(variables)
    }
}
