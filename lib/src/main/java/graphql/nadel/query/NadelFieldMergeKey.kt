package graphql.nadel.query

/**
 * Identifies structurally equivalent fields for compaction across object types.
 */
internal class NadelFieldMergeKey(
    private val field: NadelField,
) {
    override fun hashCode(): Int {
        return field.mergeHashCode
    }

    override fun equals(other: Any?): Boolean {
        return this === other ||
            other is NadelFieldMergeKey && field.mergeEquals(other.field)
    }
}
