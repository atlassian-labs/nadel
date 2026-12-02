package graphql.nadel.query

import graphql.language.Directive

data class NadelConditionalDirective(
    val dependsOn: NadelIncludeDependsOn,
    val directive: Directive,
)
