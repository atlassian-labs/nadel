package graphql.nadel.tests.next.fixtures.rename

import graphql.execution.ExecutionId
import graphql.nadel.NadelExecutionHints
import graphql.nadel.NadelExecutionInput
import graphql.nadel.ServiceExecution
import graphql.nadel.tests.next.NadelIntegrationTest

//
// We cant make this test variation because it throws the bug exception (the bug is hint fixed) and hence
// the snapshot capture throws an exception and the test framework capturing cant handle it
//
// class RenamedTopLevelHintOffWithErrorTest : RenamedTopLevelTestBase(hintOn = false, errorReturned = true)
//
class RenamedTopLevelHintOnWithErrorTest : RenamedTopLevelTestBase(hintOn = true, errorReturned = true)
class RenamedTopLevelHintOnNoErrorTest : RenamedTopLevelTestBase(hintOn = true, errorReturned = false)
class RenamedTopLevelHintOffNoErrorTest : RenamedTopLevelTestBase(hintOn = false, errorReturned = false)

/**
 * This asserts a fix to a BUG where a service execution that did a deep rename on
 * a top level field would throw a NPE it returned no data.
 */
abstract class RenamedTopLevelTestBase(
    private val hintOn: Boolean,
    private val errorReturned: Boolean,
) : NadelIntegrationTest(
    query = """
        query {
          projectsByAri {
            name
          }
        }
    """.trimIndent(),
    services = listOf(
        Service(
            name = "townsquare",
            overallSchema = """
                type Query {
                  townsquare: TownsquareQueryApi @namespaced
                  projectsByAri: Project @renamed(from: "townsquare.projectsByAri")
                }

                type TownsquareQueryApi {
                  projectsByAri: Project
                }

                type Project {
                  name: String
                }
            """.trimIndent(),
            underlyingSchema = """
                type Query {
                  townsquare: TownsquareQueryApi
                }

                type TownsquareQueryApi {
                  projectsByAri: Project
                }

                type Project {
                  name: String
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") { type ->
                        type.dataFetcher("townsquare") { env ->
                            mapOf(
                                "projectsByAri" to mapOf("name" to "projectName"),
                            )
                        }
                    }
            },
        ),
    ),
) {
    override fun makeServiceExecution(service: Service): ServiceExecution {
        if (errorReturned) {
            return ServiceExecution {
                throw IllegalStateException("This should result in an error")
            }
        }
        return super.makeServiceExecution(service)
    }

    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .leaveServiceResultAloneHint { hintOn }
    }

    override fun makeExecutionInput(): NadelExecutionInput.Builder {
        return super.makeExecutionInput()
            .executionId(ExecutionId.from("12345"))
    }
}
