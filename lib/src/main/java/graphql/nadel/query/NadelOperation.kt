package graphql.nadel.query

import graphql.language.Directive
import graphql.language.VariableDefinition
import graphql.nadel.NadelOperationKind
import graphql.schema.GraphQLSchema

data class NadelOperation(
    val schema: GraphQLSchema,
    val variableDefinitions: List<VariableDefinition>,
    val operationKind: NadelOperationKind,
    val operationName: String,
    val topLevelFields: List<NadelField>,
    val fieldDirectives: Map<NadelField, List<NadelConditionalDirective>> = emptyMap(),
    val operationDirectives: List<Directive> = emptyList(),
)
