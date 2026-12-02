package graphql.nadel.query.argument

import graphql.language.NullValue as LangNullValue
import graphql.language.Value as LangValue
import graphql.language.VariableDefinition
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.whenValue
import graphql.schema.GraphQLInputType

/**
 * Custom scalars are treated as JSON values and passed through without scalar-specific coercion.
 */
data class NadelArgumentCustomScalarValue(
    val value: NadelArgumentValue,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return value.toValue(variables)
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        val value = toValue(variables)
        if (value is LangNullValue) {
            return null
        }
        return value
    }

    companion object {
        internal fun parseCustomScalar(
            value: LangValue<*>,
            variableDefinitions: Map<String, VariableDefinition>,
        ): NadelArgumentValue {
            return value.whenValue(
                arrayValue = {
                    NadelArgumentArrayValue(
                        value = it.values.map { element ->
                            parseCustomScalar(element, variableDefinitions)
                        },
                    )
                },
                booleanValue = {
                    NadelArgumentBooleanValue(value = it.isValue)
                },
                enumValue = {
                    NadelArgumentEnumValue(value = it.name)
                },
                floatValue = {
                    NadelArgumentFloatValue(value = it.value)
                },
                intValue = {
                    NadelArgumentIntValue(value = it.value)
                },
                nullValue = {
                    NadelArgumentNullValue
                },
                objectValue = {
                    NadelArgumentObjectValue(
                        fields = it.objectFields.associate { field ->
                            field.name to parseCustomScalar(field.value, variableDefinitions)
                        },
                    )
                },
                stringValue = {
                    NadelArgumentStringValue(value = it.value!!)
                },
                variableReference = {
                    val variableDefinition = variableDefinitions[it.name]!!

                    NadelArgumentVariableReference(
                        varName = it.name,
                        variableDefinition = variableDefinition,
                        defaultValue = variableDefinition.defaultValue?.let { defaultValue ->
                            parseCustomScalar(defaultValue, emptyMap())
                        },
                        sourceLocation = it.sourceLocation,
                    )
                },
            )
        }
    }
}
