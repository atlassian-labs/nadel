package graphql.nadel.query

import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLUnmodifiedType

internal class NadelOperationFactoryLocalCache : NadelOperationFactoryCache {
    private val objectTypeConditionsCache = HashMap<List<GraphQLUnmodifiedType>, List<GraphQLObjectType>>()
    private val possibleObjectTypesCache = HashMap<GraphQLUnmodifiedType, Set<GraphQLObjectType>>()
    private val narrowingResultCache = HashMap<Set<List<GraphQLUnmodifiedType>>, Boolean>()

    override fun getObjectTypeConditions(
        key: List<GraphQLUnmodifiedType>,
        onCacheMiss: (List<GraphQLUnmodifiedType>) -> List<GraphQLObjectType>,
    ): List<GraphQLObjectType> {
        return objectTypeConditionsCache.computeIfAbsent(key, onCacheMiss)
    }

    override fun getPossibleObjectTypes(
        key: GraphQLUnmodifiedType,
        onCacheMiss: (GraphQLUnmodifiedType) -> Set<GraphQLObjectType>,
    ): Set<GraphQLObjectType> {
        return possibleObjectTypesCache.computeIfAbsent(key, onCacheMiss)
    }

    override fun getNarrowingResult(
        key: Set<List<GraphQLUnmodifiedType>>,
        onCacheMiss: (Set<List<GraphQLUnmodifiedType>>) -> Boolean,
    ): Boolean {
        return narrowingResultCache.computeIfAbsent(key, onCacheMiss)
    }
}
