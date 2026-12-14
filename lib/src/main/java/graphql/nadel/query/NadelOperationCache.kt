package graphql.nadel.query

import graphql.schema.GraphQLSchema

/**
 * Cache for [NadelOperation] objects.
 *
 * Instances are scoped to one Nadel instance and schema. Implementations must support concurrent access.
 * Keys and cached operations must not be mutated.
 */
@JvmSuppressWildcards
interface NadelOperationCache {
    fun getOperation(
        key: Key,
        onCacheMiss: (Key) -> NadelOperation,
    ): NadelOperation

    sealed interface Key
}

internal data class NadelOperationCacheKey(
    val schema: GraphQLSchema,
    val query: String,
    val operationName: String?,
    val deferSupport: Boolean,
    @Deprecated("Legacy defer compatibility only")
    val legacyDeferMerging: Boolean,
) : NadelOperationCache.Key
