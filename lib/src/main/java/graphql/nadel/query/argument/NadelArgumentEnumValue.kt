package graphql.nadel.query.argument

import graphql.language.EnumValue as LangEnumValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.schema.GraphQLInputType

data class NadelArgumentEnumValue(
    val value: String,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangEnumValue(value)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return toValue(variables)
    }
}
