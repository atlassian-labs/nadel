package graphql.nadel.query

import graphql.GraphQLContext
import graphql.com.google.common.collect.ImmutableListMultimap
import graphql.execution.RawVariables
import graphql.execution.ValuesResolver
import graphql.execution.directives.DirectivesResolver
import graphql.execution.directives.OperationDirectivesResolver
import graphql.execution.directives.QueryDirectives
import graphql.language.Directive
import graphql.language.VariableDefinition
import graphql.nadel.NadelOperationKind
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.fastMapNotNull
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.ExecutableNormalizedOperation
import graphql.schema.GraphQLSchema
import java.util.Locale

data class NadelOperation(
    val schema: GraphQLSchema,
    val variableDefinitions: List<VariableDefinition>,
    val operationKind: NadelOperationKind,
    val operationName: String?,
    val topLevelFields: List<NadelField>,
    val fieldDirectives: Map<NadelField, List<NadelConditionalDirective>> = emptyMap(),
    val operationDirectives: List<Directive> = emptyList(),
) {
    fun makeLegacyExecutable(
        variables: JsonMap,
        graphQLContext: GraphQLContext,
        locale: Locale,
    ): ExecutableNormalizedOperation {
        val coercedVariables = ValuesResolver.coerceVariableValues(
            schema,
            variableDefinitions,
            RawVariables.of(variables),
            graphQLContext,
            locale,
        )
        val executableFieldDirectives = mutableMapOf<ExecutableNormalizedField, QueryDirectives>()
        var fieldCount = 0
        var depth = 0
        val executableFields = topLevelFields.fastMapNotNull {
            it.makeLegacyExecutable(variables) { field, executableField ->
                fieldCount++
                depth = maxOf(depth, executableField.level)
                fieldDirectives[field]?.let { directives ->
                    val includedDirectives = directives
                        .asSequence()
                        .filter { it.dependsOn.evaluate(variables) }
                        .map { it.directive }
                        .distinct()
                        .toList()
                    if (includedDirectives.isNotEmpty()) {
                        executableFieldDirectives[executableField] = NadelQueryDirectives(
                            includedDirectives,
                            schema,
                            coercedVariables,
                            graphQLContext,
                            locale,
                        )
                    }
                }
            }
        }

        val executableOperationDirectives = OperationDirectivesResolver.toAppliedDirectivesByName(
            DirectivesResolver().toAppliedDirectives(operationDirectives, schema, coercedVariables, graphQLContext, locale),
        )

        return ExecutableNormalizedOperation(
            operationKind.astOperation,
            operationName,
            executableOperationDirectives,
            executableFields,
            ImmutableListMultimap.of(),
            emptyMap(),
            executableFieldDirectives,
            ImmutableListMultimap.of(),
            fieldCount,
            depth,
        )
    }
}
