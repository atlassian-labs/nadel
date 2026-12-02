package graphql.nadel.query.argument

import graphql.execution.InputMapDefinesTooManyFieldsException
import graphql.execution.NonNullableValueCoercedAsNullException
import graphql.execution.OneOfNullValueException
import graphql.execution.OneOfTooManyKeysException
import graphql.i18n.I18n
import graphql.language.NullValue as LangNullValue
import graphql.language.ObjectField
import graphql.language.ObjectValue as LangObjectValue
import graphql.language.Value as LangValue
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.unwrapNonNull
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLNonNull
import java.util.Locale

data class NadelArgumentObjectValue(
    val fields: Map<String, NadelArgumentValue>,
) : NadelArgumentValue() {
    internal override fun toValue(variables: JsonMap): LangValue<*> {
        return LangObjectValue(fields.map { (name, value) ->
            ObjectField(name, value.toValue(variables))
        })
    }

    protected override fun makeExecutableValue(variables: JsonMap, type: GraphQLInputType): Any? {
        val unwrappedType = type.unwrapNonNull() as GraphQLInputObjectType

        validateFieldsExistInType(unwrappedType)
        validateOneOfFieldCount(unwrappedType, fields.size)

        return unwrappedType.fields
            .asSequence()
            .mapNotNull { field ->
                val fieldType = field.type
                val value = fields[field.name]?.makeExecutable(variables, fieldType)
                if (value == null && fieldType is GraphQLNonNull && !field.inputFieldDefaultValue.isSet) {
                    throw NonNullableValueCoercedAsNullException(field)
                }
                value?.checkNonNullable(field)
                    ?.let { field.name to it }
            }
            .toMap()
            .also { values ->
                validateOneOfInputValue(unwrappedType, values)
            }
    }

    private fun validateFieldsExistInType(type: GraphQLInputObjectType) {
        fields.keys.forEach { name ->
            if (type.getField(name) == null) {
                throw InputMapDefinesTooManyFieldsException(type, name)
            }
        }
    }

    private fun validateOneOfInputValue(
        type: GraphQLInputObjectType,
        values: Map<String, NormalizedInputValue>,
    ) {
        if (!type.isOneOf) {
            return
        }

        validateOneOfFieldCount(type, values.size)
        val (fieldName, fieldValue) = values.entries.single()
        if (fieldValue.value == null || fieldValue.value is LangNullValue) {
            throw OneOfNullValueException(
                I18n.i18n(I18n.BundleType.Execution, Locale.getDefault())
                    .msg("Execution.handleOneOfValueIsNullError", "${type.name}.$fieldName"),
            )
        }
    }

    companion object {
        internal fun validateOneOfFieldCount(type: GraphQLInputObjectType, fieldCount: Int) {
            if (type.isOneOf && fieldCount != 1) {
                throw OneOfTooManyKeysException(
                    I18n.i18n(I18n.BundleType.Execution, Locale.getDefault())
                        .msg("Execution.handleOneOfNotOneFieldError", type.name),
                )
            }
        }
    }
}
