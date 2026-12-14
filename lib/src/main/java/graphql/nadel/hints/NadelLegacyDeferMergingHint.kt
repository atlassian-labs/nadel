package graphql.nadel.hints

fun interface NadelLegacyDeferMergingHint {
    operator fun invoke(): Boolean
}
