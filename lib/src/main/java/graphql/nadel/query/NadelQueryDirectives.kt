package graphql.nadel.query

import graphql.GraphQLContext
import graphql.execution.CoercedVariables
import graphql.execution.directives.DirectivesResolver
import graphql.execution.directives.QueryAppliedDirective
import graphql.execution.directives.QueryDirectives
import graphql.language.Directive
import graphql.language.Field
import graphql.normalized.NormalizedInputValue
import graphql.schema.GraphQLDirective
import graphql.schema.GraphQLSchema
import java.util.Locale

// GraphQL Java's QueryDirectivesImpl requires original AST fields, which the cached operation does not retain.
internal class NadelQueryDirectives(
    directives: List<Directive>,
    schema: GraphQLSchema,
    variables: CoercedVariables,
    graphQLContext: GraphQLContext,
    locale: Locale,
) : QueryDirectives {
    private val resolvedDirectives by lazy {
        val resolved = resolver.resolveDirectives(directives, schema, variables, graphQLContext, locale).inverse()
        directives.mapNotNull { resolved[it] }
    }

    private val directivesByName by lazy {
        resolvedDirectives.groupBy { it.name }
    }

    private val appliedDirectivesByName by lazy {
        resolvedDirectives.asSequence()
            .map { resolver.toAppliedDirective(it) }
            .groupBy { it.name }
    }

    override fun getImmediateAppliedDirectivesByName(): Map<String, List<QueryAppliedDirective>> {
        return appliedDirectivesByName
    }

    override fun getImmediateAppliedDirective(directiveName: String): List<QueryAppliedDirective> {
        return appliedDirectivesByName[directiveName].orEmpty()
    }

    override fun getImmediateDirectivesByName(): Map<String, List<GraphQLDirective>> {
        return directivesByName
    }

    override fun getImmediateDirective(directiveName: String): List<GraphQLDirective> {
        return directivesByName[directiveName].orEmpty()
    }

    override fun getImmediateAppliedDirectivesByField(): Map<Field, List<QueryAppliedDirective>> {
        throw UnsupportedOperationException("Original AST fields are not retained")
    }

    override fun getImmediateDirectivesByField(): Map<Field, List<GraphQLDirective>> {
        throw UnsupportedOperationException("Original AST fields are not retained")
    }

    override fun getNormalizedInputValueByImmediateAppliedDirectives(): Map<QueryAppliedDirective, Map<String, NormalizedInputValue>> {
        throw UnsupportedOperationException("Normalized directive arguments are not supported")
    }

    private companion object {
        val resolver = DirectivesResolver()
    }
}
