package graphql.nadel.hints

fun interface NadelNamespacedSubscriptionTypenameHint {
    /**
     * Determines whether the introspection service resolves the `__typename` of a `@namespaced` field in a
     * subscription, as it does in a query or mutation, rather than returning nothing.
     *
     * The introspection service then answers the same query differently, so a cache of its results must key on
     * this hint.
     */
    operator fun invoke(): Boolean
}
