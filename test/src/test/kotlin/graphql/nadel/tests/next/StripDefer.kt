package graphql.nadel.tests.next

import graphql.language.AstPrinter
import graphql.language.Directive
import graphql.language.Field
import graphql.language.FragmentDefinition
import graphql.language.FragmentSpread
import graphql.language.InlineFragment
import graphql.language.Node
import graphql.language.NodeTraverser
import graphql.language.NodeVisitorStub
import graphql.language.OperationDefinition
import graphql.language.Selection
import graphql.language.SelectionSet
import graphql.language.SelectionSetContainer
import graphql.language.VariableReference
import graphql.parser.Parser
import graphql.util.TraversalControl
import graphql.util.TraverserContext
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

fun stripDefer(query: String): String {
    return Parser.parse(query)
        .children
        .map { child ->
            when (child) {
                is OperationDefinition -> child.transform { builder ->
                    builder.selectionSet(stripDefer(child.selectionSet))
                }
                is FragmentDefinition -> child.transform { builder ->
                    builder.selectionSet(stripDefer(child.selectionSet))
                }
                is SelectionSetContainer<*> -> throw UnsupportedOperationException()
                else -> child
            }
        }
        .let(::removeUnusedVariables)
        .joinToString("\n") {
            AstPrinter.printAst(it)
        }
}

/**
 * We need to remove unused variables left dangling after stripping defer directives.
 * e.g. if `$var` was only referenced by `@defer(if: $var)` then we need to remove `$var` from the [OperationDefinition].
 */
private fun removeUnusedVariables(definitions: List<Node<*>>): List<Node<*>> {
    val fragmentsByName = definitions
        .filterIsInstance<FragmentDefinition>()
        .associateBy { it.name }
    val traverser = NodeTraverser(emptyMap()) { node ->
        if (node is FragmentSpread) {
            node.children + listOfNotNull(fragmentsByName[node.name])
        } else {
            node.children
        }
    }
    return definitions.map { definition ->
        if (definition is OperationDefinition) {
            val referencedVariableNames = getReferencedVariableNames(traverser, definition)
            definition.transform { builder ->
                builder.variableDefinitions(definition.variableDefinitions.filter { it.name in referencedVariableNames })
            }
        } else {
            definition
        }
    }
}

private fun getReferencedVariableNames(traverser: NodeTraverser, definition: OperationDefinition): Set<String> {
    val variables = mutableSetOf<String>()
    traverser.preOrder(object : NodeVisitorStub() {
        override fun visitVariableReference(node: VariableReference, context: TraverserContext<Node<*>>): TraversalControl {
            variables.add(node.name)
            return TraversalControl.CONTINUE
        }
    }, definition)
    return variables
}

private fun stripDefer(selectionSet: SelectionSet): SelectionSet {
    return selectionSet.transform {
        it.selections(selectionSet.selections.map(::stripDefer))
    }
}

private fun stripDefer(selection: Selection<*>): Selection<*> {
    return when (selection) {
        is Field -> selection.transform {
            it
                .directives(stripDefer(selection.directives))
                .selectionSet(selection.selectionSet?.let(::stripDefer))
        }
        is FragmentSpread -> selection.transform {
            it.directives(stripDefer(selection.directives))
        }
        is InlineFragment -> selection.transform {
            it
                .directives(stripDefer(selection.directives))
                .selectionSet(selection.selectionSet?.let(::stripDefer))
        }
        else -> throw UnsupportedOperationException()
    }
}

private fun stripDefer(directives: List<Directive>): List<Directive> {
    return directives
        .filterNot { it.name == "defer" }
}

class StripDeferTest {
    @TestFactory
    fun `removes unused defer variables`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val query: String,
            val expectedVariables: Map<String?, List<String>>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val query = testCase.query

            // When
            val stripped = Parser.parse(stripDefer(query))

            // Then
            assertEquals(
                testCase.expectedVariables,
                stripped.getDefinitionsOfType(OperationDefinition::class.java).associate { operation ->
                    operation.name to operation.variableDefinitions.map { it.name }
                },
            )
        }

        return listOf(
            TestCase(
                name = "removes a defer-only variable",
                query = """
                    query Deferred(${'$'}deferDetails: Boolean!) {
                        ... @defer(if: ${'$'}deferDetails) {
                            status
                        }
                    }
                """.trimIndent(),
                expectedVariables = mapOf(
                    "Deferred" to emptyList(),
                ),
            ),
            TestCase(
                name = "keeps variables referenced by arguments and other directives",
                query = """
                    query Shared(${'$'}deferOnly: Boolean!, ${'$'}included: Boolean!, ${'$'}skipped: Boolean!, ${'$'}id: ID!) {
                        catalog(filter: { ids: [${'$'}id] }) {
                            ... @defer(if: ${'$'}deferOnly) {
                                ... @defer(if: ${'$'}included) {
                                    status @include(if: ${'$'}included)
                                    extra @skip(if: ${'$'}skipped)
                                }
                            }
                        }
                    }
                """.trimIndent(),
                expectedVariables = mapOf(
                    "Shared" to listOf("included", "skipped", "id"),
                ),
            ),
            TestCase(
                name = "follows named fragments separately for each operation",
                query = """
                    query Deferred(${'$'}condition: Boolean!, ${'$'}show: Boolean!) {
                        ...Details
                    }
                    query Included(${'$'}condition: Boolean!) {
                        ...Other
                    }
                    fragment Details on Query {
                        ...Shared @defer(if: ${'$'}condition) @include(if: ${'$'}show)
                    }
                    fragment Shared on Query {
                        status
                    }
                    fragment Other on Query {
                        status @include(if: ${'$'}condition)
                    }
                """.trimIndent(),
                expectedVariables = mapOf(
                    "Deferred" to listOf("show"),
                    "Included" to listOf("condition"),
                ),
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun removesDeferFromFields() {
        // language=GraphQL
        val query = """
            query {
              issues {
                __typename @defer
                assignee @defer
                included @include {
                  name @defer
                }
              }
              me @defer {
                name
              }
              ... {
                name
              }
              ... @defer {
                name
              }
            }
        """.trimIndent()

        val expected = AstPrinter.printAst(
            Parser().parseDocument(
                // language=GraphQL
                """
                    {
                      issues {
                        __typename
                        assignee
                        included @include {
                          name
                        }
                      }
                      me {
                        name
                      }
                      ... {
                        name
                      }
                      ... {
                        name
                      }
                    }
                """.trimIndent()
            ),
        ).trim()

        // When
        val stripped = stripDefer(query)

        // Then
        assertTrue(stripped == expected)
    }

    @Test
    fun removesDeferFromFragmentDefinition() {
        // language=GraphQL
        val query = """
            query {
              issues {
                __typename @defer
              }
            }
            fragment Defer on Query {
              ... @defer {
                issues @defer {
                  name @defer @include
                }
              }
            }
        """.trimIndent()

        val expected = AstPrinter.printAst(
            // language=GraphQL
            Parser().parseDocument(
                """
                    {
                      issues {
                        __typename
                      }
                    }
                    fragment Defer on Query {
                      ... {
                        issues {
                          name @include
                        }
                      }
                    }
                """.trimIndent()
            ),
        ).replace("\n{2}".toRegex(), "\n").trim()

        // When
        val stripped = stripDefer(query)

        // Then
        assertTrue(stripped == expected)
    }
}
