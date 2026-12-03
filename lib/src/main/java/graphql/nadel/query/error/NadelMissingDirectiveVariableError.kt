package graphql.nadel.query.error

import graphql.nadel.error.NadelGraphQLErrorException

class NadelMissingDirectiveVariableError(
    val variableName: String,
) : NadelGraphQLErrorException(
    message = "Variable '\$$variableName' was not provided and has no default value for non-null directive argument 'if' of type 'Boolean!'.",
)
