package graphql.nadel.hints

import graphql.nadel.Service

fun interface NadelNamespacedSubscriptionTypenameHint {
    /**
     * Determines whether a subscription's `__typename` under a `@namespaced` field is resolved by the service of
     * the field subscribed to, rather than by the introspection service, which returns nothing for a subscription.
     *
     * @param service the service that owns the field subscribed to
     * @return true to send the `__typename` to that service
     */
    operator fun invoke(service: Service): Boolean
}
