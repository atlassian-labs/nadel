package graphql.nadel.hints

@Deprecated("Legacy defer compatibility only")
fun interface NadelLegacyDeferMergingHint {
    @Deprecated("Legacy defer compatibility only")
    operator fun invoke(): Boolean
}
