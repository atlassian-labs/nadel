package graphql.nadel.hints

import graphql.nadel.Service

/**
 * A hint that covers how service execution results are handled.  This avoids a bug
 * with deep renames and service execution results that have no data in them (such as 503 call to a service)
 */
fun interface NadelLeaveServiceResultAloneHint {
    operator fun invoke(service: Service): Boolean
}
