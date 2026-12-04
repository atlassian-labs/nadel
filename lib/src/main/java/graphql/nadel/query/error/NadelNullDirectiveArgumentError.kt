package graphql.nadel.query.error

import graphql.nadel.error.NadelGraphQLErrorException

class NadelNullDirectiveArgumentError(
    val variableName: String,
) : NadelGraphQLErrorException(
    message = "Variable '\$$variableName' supplied null for non-null directive argument 'if' of type 'Boolean!'.",
)
