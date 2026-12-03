package graphql.nadel.query

internal object NadelOperationFactoryLocalCache : NadelOperationFactoryCache.Factory {
    override fun <K : Any, V : Any> createObjectTypeConditionsCache(): MutableMap<K, V> {
        return HashMap()
    }

    override fun <K : Any, V : Any> createPossibleObjectTypesCache(): MutableMap<K, V> {
        return HashMap()
    }

    override fun <K : Any, V : Any> createNarrowingResultCache(): MutableMap<K, V> {
        return HashMap()
    }
}
