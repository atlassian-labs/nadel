package graphql.nadel.query.argument

import graphql.language.NullValue as LangNullValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLInputType

data object NadelArgumentNullValue : NadelArgumentValue() {
    private val value: LangNullValue = LangNullValue.of()

    internal fun makeExecutable(
        type: GraphQLInputType,
    ): NormalizedInputValue {
        return makeExecutable(emptyMap(), type)!!
    }

    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return value
    }

    override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return null
    }
}
