package graphql.nadel.query

import graphql.Directives.IncludeDirective
import graphql.Directives.SkipDirective
import graphql.language.BooleanValue
import graphql.language.Selection
import graphql.language.Value
import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.fastFold
import graphql.nadel.engine.util.whenSelection
import graphql.nadel.engine.util.whenValue
import graphql.nadel.query.error.NadelMissingDirectiveVariableError
import graphql.nadel.query.error.NadelNullDirectiveArgumentError

fun getIncludeDependsOn(
    variableDefinitions: Map<String, VariableDefinition>,
    selection: Selection<*>,
): NadelIncludeDependsOn {
    val skips = getIncludeDependsOn(variableDefinitions, selection, directiveName = SkipDirective.name, truthy = false)
    val includes = getIncludeDependsOn(variableDefinitions, selection, directiveName = IncludeDirective.name, truthy = true)
    return skips.and(includes)
}

fun getIncludeDependsOn(
    variableDefinitions: Map<String, VariableDefinition>,
    selection: Selection<*>,
    directiveName: String,
    truthy: Boolean,
): NadelIncludeDependsOn {
    val skip = selection.whenSelection(
        field = {
            it.getDirectives(directiveName)
        },
        fragmentSpread = {
            it.getDirectives(directiveName)
        },
        inlineFragment = {
            it.getDirectives(directiveName)
        },
    )

    return if (skip.isNotEmpty()) {
        skip.fastFold(NadelIncludeDependsOn.True as NadelIncludeDependsOn) { acc, directive ->
            acc.and(
                NadelIncludeDependsOn.from(
                    value = directive.getArgument("if").value,
                    truthy = truthy,
                    variableDefinitions = variableDefinitions,
                ),
            )
        }
    } else {
        return NadelIncludeDependsOn.True
    }
}

sealed class NadelIncludeDependsOn {
    abstract fun evaluate(variables: JsonMap): Boolean

    fun and(other: NadelIncludeDependsOn): NadelIncludeDependsOn {
        return when {
            this is False || other is False -> False
            this is True -> other
            other is True -> this
            other == this -> this
            else -> And(this, other)
        }
    }

    fun or(other: NadelIncludeDependsOn): NadelIncludeDependsOn {
        return when {
            this is True || other is True -> True
            this is False -> other
            other is False -> this
            other == this -> this
            else -> Or(this, other)
        }
    }

    fun not(): NadelIncludeDependsOn {
        return when (this) {
            True -> False
            False -> True
            is Not -> condition
            else -> Not(this)
        }
    }

    sealed class Constant(val value: Boolean) : NadelIncludeDependsOn() {
        final override fun evaluate(variables: JsonMap): Boolean {
            return value
        }
    }

    data object True : Constant(true)

    data object False : Constant(false)

    data class Not(val condition: NadelIncludeDependsOn) : NadelIncludeDependsOn() {
        override fun evaluate(variables: JsonMap): Boolean {
            return !condition.evaluate(variables)
        }
    }

    data class And(val first: NadelIncludeDependsOn, val second: NadelIncludeDependsOn) : NadelIncludeDependsOn() {
        private val hash = 31 * first.hashCode() + second.hashCode()

        override fun hashCode(): Int {
            return hash
        }

        override fun evaluate(variables: JsonMap): Boolean {
            return first.evaluate(variables) && second.evaluate(variables)
        }
    }

    data class Or(val first: NadelIncludeDependsOn, val second: NadelIncludeDependsOn) : NadelIncludeDependsOn() {
        private val hash = 31 * first.hashCode() + second.hashCode()

        override fun hashCode(): Int {
            return hash
        }

        override fun evaluate(variables: JsonMap): Boolean {
            return first.evaluate(variables) || second.evaluate(variables)
        }
    }

    sealed class Variable : NadelIncludeDependsOn() {
        protected fun getVariableValue(variables: JsonMap, name: String, default: Constant?): Any {
            val value = variables[name]
            return when {
                value != null -> value
                variables.containsKey(name) -> throw NadelNullDirectiveArgumentError(name)
                else -> default?.value ?: throw NadelMissingDirectiveVariableError(name)
            }
        }
    }

    data class VariableTrue(
        val name: String,
        val default: NadelIncludeDependsOn.Constant?,
    ) : Variable() {
        private val hash = 31 * name.hashCode() + (default?.hashCode() ?: 0)

        override fun hashCode(): Int {
            return hash
        }

        override fun evaluate(variables: JsonMap): Boolean {
            return getVariableValue(variables, name, default) == true
        }
    }

    data class VariableFalse(
        val name: String,
        val default: NadelIncludeDependsOn.Constant?,
    ) : Variable() {
        private val hash = 31 * name.hashCode() + (default?.hashCode() ?: 0)

        override fun hashCode(): Int {
            return hash
        }

        override fun evaluate(variables: JsonMap): Boolean {
            return getVariableValue(variables, name, default) == false
        }
    }

    companion object {
        fun from(boolean: Boolean): NadelIncludeDependsOn.Constant {
            return if (boolean) True else False
        }

        fun from(
            value: Value<*>,
            truthy: Boolean,
            variableDefinitions: Map<String, VariableDefinition>,
        ): NadelIncludeDependsOn {
            return if (value is VariableReference) {
                if (truthy) {
                    VariableTrue(value.name, getDefaultValue(variableDefinitions, value))
                } else {
                    VariableFalse(value.name, getDefaultValue(variableDefinitions, value))
                }
            } else if (value is BooleanValue) {
                from(value.isValue == truthy)
            } else {
                throw IllegalArgumentException()
            }
        }
    }
}

private fun getDefaultValue(
    variableDefinitions: Map<String, VariableDefinition>,
    value: VariableReference,
): NadelIncludeDependsOn.Constant? {
    val variableDefinition = variableDefinitions[value.name]!! // todo: throw better argument here

    return variableDefinition.defaultValue?.whenValue(
        arrayValue = {
            throw IllegalArgumentException()
        },
        booleanValue = {
            NadelIncludeDependsOn.from(it.isValue)
        },
        enumValue = {
            throw IllegalArgumentException()
        },
        floatValue = {
            throw IllegalArgumentException()
        },
        intValue = {
            throw IllegalArgumentException()
        },
        nullValue = {
            throw IllegalArgumentException()
        },
        objectValue = {
            throw IllegalArgumentException()
        },
        stringValue = {
            throw IllegalArgumentException()
        },
        variableReference = {
            throw IllegalArgumentException()
        },
    )
}
