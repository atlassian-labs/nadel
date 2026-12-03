package graphql.nadel.query

import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLUnmodifiedType

/**
 * Interface for upstream to provide custom caches for frequently computed results that can be cached for performance.
 *
 * Factory methods must return independent maps; shared instances require concurrent maps.
 * Keys and cached results must not be mutated.
 */
@JvmSuppressWildcards
class NadelOperationFactoryCache internal constructor(factory: Factory) {
    private val objectTypeConditionsCache = factory.createObjectTypeConditionsCache<List<GraphQLUnmodifiedType>, List<GraphQLObjectType>>()
    private val possibleObjectTypesCache = factory.createPossibleObjectTypesCache<GraphQLUnmodifiedType, Set<GraphQLObjectType>>()
    private val narrowingResultCache = factory.createNarrowingResultCache<Set<List<GraphQLUnmodifiedType>>, Boolean>()

    interface Factory {
        fun <K : Any, V : Any> createObjectTypeConditionsCache(): MutableMap<K, V>

        fun <K : Any, V : Any> createPossibleObjectTypesCache(): MutableMap<K, V>

        fun <K : Any, V : Any> createNarrowingResultCache(): MutableMap<K, V>
    }

    @JvmSynthetic
    internal fun getObjectTypeConditions(
        key: List<GraphQLUnmodifiedType>,
        onCacheMiss: (List<GraphQLUnmodifiedType>) -> List<GraphQLObjectType>,
    ): List<GraphQLObjectType> {
        return objectTypeConditionsCache.computeIfAbsent(key, onCacheMiss)
    }

    @JvmSynthetic
    internal fun getPossibleObjectTypes(
        key: GraphQLUnmodifiedType,
        onCacheMiss: (GraphQLUnmodifiedType) -> Set<GraphQLObjectType>,
    ): Set<GraphQLObjectType> {
        return possibleObjectTypesCache.computeIfAbsent(key, onCacheMiss)
    }

    @JvmSynthetic
    internal fun getNarrowingResult(
        key: Set<List<GraphQLUnmodifiedType>>,
        onCacheMiss: (Set<List<GraphQLUnmodifiedType>>) -> Boolean,
    ): Boolean {
        return narrowingResultCache.computeIfAbsent(key, onCacheMiss)
    }
}
