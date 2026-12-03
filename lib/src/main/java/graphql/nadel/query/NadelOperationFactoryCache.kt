package graphql.nadel.query

import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLUnmodifiedType

/**
 * Interface for upstream to provide custom caches for frequently computed results that can be cached for performance.
 *
 * Shared implementations must support concurrent access. Keys and cached results must not be mutated.
 */
@JvmSuppressWildcards
interface NadelOperationFactoryCache {
    fun getObjectTypeConditions(
        key: List<GraphQLUnmodifiedType>,
        onCacheMiss: (List<GraphQLUnmodifiedType>) -> List<GraphQLObjectType>,
    ): List<GraphQLObjectType>

    fun getPossibleObjectTypes(
        key: GraphQLUnmodifiedType,
        onCacheMiss: (GraphQLUnmodifiedType) -> Set<GraphQLObjectType>,
    ): Set<GraphQLObjectType>

    fun getNarrowingResult(
        key: Set<List<GraphQLUnmodifiedType>>,
        onCacheMiss: (Set<List<GraphQLUnmodifiedType>>) -> Boolean,
    ): Boolean
}
