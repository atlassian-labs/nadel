package graphql.nadel.hints

fun interface NadelNewQueryFactoryHint {
    operator fun invoke(): Boolean
}
