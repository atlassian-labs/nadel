package graphql.nadel.query.error

import graphql.ErrorType
import graphql.nadel.error.NadelGraphQLErrorException

class NadelParseOperationMaxFieldCountExceededException(
    private val maxFieldCount: Int,
) : NadelGraphQLErrorException(
    message = "Maximum field count exceeded. ${maxFieldCount + 1} > $maxFieldCount",
    errorClassification = ErrorType.ExecutionAborted,
)
