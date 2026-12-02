package graphql.nadel.query.argument

import graphql.language.EnumValue as LangEnumValue
import graphql.language.StringValue as LangStringValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.unwrapNonNull
import graphql.schema.GraphQLEnumType
import graphql.schema.GraphQLInputType

data class NadelArgumentStringValue(
    val value: String,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangStringValue(value)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        return when (val unwrappedType = type.unwrapNonNull()) {
            is GraphQLEnumType -> {
                if (unwrappedType.getValue(value) != null) {
                    LangEnumValue(value)
                } else {
                    throw IllegalArgumentException("Invalid enum value")
                }
            }
            else -> toValue(variables)
        }
    }
}
