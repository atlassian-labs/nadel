package graphql.nadel.query

import graphql.ErrorType
import graphql.nadel.error.NadelGraphQLErrorException

class NadelParseOperationMaxDepthExceededException(
    private val maxDepth: Int,
) : NadelGraphQLErrorException(
    message = "Maximum query depth exceeded. ${maxDepth + 1} > $maxDepth",
    errorClassification = ErrorType.ExecutionAborted,
)

class NadelParseOperationMaxFieldCountExceededException(
    private val maxFieldCount: Int,
) : NadelGraphQLErrorException(
    message = "Maximum field count exceeded. ${maxFieldCount + 1} > $maxFieldCount",
    errorClassification = ErrorType.ExecutionAborted,
)
