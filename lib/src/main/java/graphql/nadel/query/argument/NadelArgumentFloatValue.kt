package graphql.nadel.query.argument

import graphql.language.FloatValue as LangFloatValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.schema.GraphQLInputType
import java.math.BigDecimal

data class NadelArgumentFloatValue(
    val value: BigDecimal,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangFloatValue(value)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return toValue(variables)
    }
}
