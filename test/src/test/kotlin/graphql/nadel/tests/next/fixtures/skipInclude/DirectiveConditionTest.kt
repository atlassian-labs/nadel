package graphql.nadel.tests.next.fixtures.skipInclude

import graphql.nadel.NadelExecutionHints
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.tests.next.NadelIntegrationTest
import org.intellij.lang.annotations.Language

class NullIncludeConditionWithTrueDefaultTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean = true) {
          always: echo
          conditional: echo @include(if: ${'$'}condition)
        }
    """.trimIndent(),
    variables = mapOf("condition" to null),
)

class NullIncludeConditionWithFalseDefaultTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean = false) {
          always: echo
          conditional: echo @include(if: ${'$'}condition)
        }
    """.trimIndent(),
    variables = mapOf("condition" to null),
)

class NullSkipConditionWithTrueDefaultTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean = true) {
          always: echo
          conditional: echo @skip(if: ${'$'}condition)
        }
    """.trimIndent(),
    variables = mapOf("condition" to null),
)

class NullSkipConditionWithFalseDefaultTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean = false) {
          always: echo
          conditional: echo @skip(if: ${'$'}condition)
        }
    """.trimIndent(),
    variables = mapOf("condition" to null),
)

class MissingRequiredIncludeConditionTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean!) {
          echo @include(if: ${'$'}condition)
        }
    """.trimIndent(),
)

class MissingRequiredSkipConditionTest : DirectiveConditionTest(
    query = """
        query(${'$'}condition: Boolean!) {
          echo @skip(if: ${'$'}condition)
        }
    """.trimIndent(),
)

class DirectiveConditionDefaultsTest : DirectiveConditionTest(
    query = """
        query(
          ${'$'}defaultTrue: Boolean = true
          ${'$'}defaultFalse: Boolean = false
          ${'$'}suppliedTrue: Boolean = false
          ${'$'}suppliedFalse: Boolean = true
        ) {
          always: echo
          includeDefaultTrue: echo @include(if: ${'$'}defaultTrue)
          includeDefaultFalse: echo @include(if: ${'$'}defaultFalse)
          skipDefaultTrue: echo @skip(if: ${'$'}defaultTrue)
          skipDefaultFalse: echo @skip(if: ${'$'}defaultFalse)
          includeSuppliedTrue: echo @include(if: ${'$'}suppliedTrue)
          includeSuppliedFalse: echo @include(if: ${'$'}suppliedFalse)
          skipSuppliedTrue: echo @skip(if: ${'$'}suppliedTrue)
          skipSuppliedFalse: echo @skip(if: ${'$'}suppliedFalse)
        }
    """.trimIndent(),
    variables = mapOf(
        "suppliedTrue" to true,
        "suppliedFalse" to false,
    ),
)

abstract class DirectiveConditionTest(
    @Language("GraphQL") query: String,
    variables: JsonMap = emptyMap(),
) : NadelIntegrationTest(
    query = query,
    variables = variables,
    services = listOf(
        Service(
            name = "echo",
            overallSchema = """
                type Query {
                  echo: String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring.type("Query") { type ->
                    type.dataFetcher("echo") { "value" }
                }
            },
        ),
    ),
) {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .newQueryFactory { true }
    }
}
