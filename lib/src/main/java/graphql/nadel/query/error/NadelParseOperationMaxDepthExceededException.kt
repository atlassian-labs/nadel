package graphql.nadel.query.error

import graphql.ErrorType
import graphql.nadel.error.NadelGraphQLErrorException

class NadelParseOperationMaxDepthExceededException(
    private val maxDepth: Int,
) : NadelGraphQLErrorException(
    message = "Maximum query depth exceeded. ${maxDepth + 1} > $maxDepth",
    errorClassification = ErrorType.ExecutionAborted,
)
