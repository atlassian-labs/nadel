package graphql.nadel.query.argument

import graphql.language.IntValue as LangIntValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.schema.GraphQLInputType
import java.math.BigInteger

data class NadelArgumentIntValue(
    val value: BigInteger,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangIntValue(value)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return toValue(variables)
    }
}
