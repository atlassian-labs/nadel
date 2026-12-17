package graphql.nadel.tests.next.fixtures.basic

import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.tests.next.NadelIntegrationTest
import graphql.nadel.tests.next.jsonDataFetcher
import kotlin.test.assertEquals

class HiddenFieldIntrospectionTest : NadelIntegrationTest(
    query = """
        query {
          __schema {
            types {
              name
              fields {
                name
              }
            }
          }
        }
    """.trimIndent(),
    variables = mapOf(),
    services = listOf(
        Service(
            name = "test",
            overallSchema = """
                type Query {
                  issueById(id: ID!): Issue
                  issueByKey(key: ID!): Issue @hidden
                  echo: String
                }
                type Issue {
                  id: ID!
                  key: String @hidden
                }
            """.trimIndent(),
            runtimeWiring = { wiring ->
                wiring
                    .type("Query") {
                        it.jsonDataFetcher("issueById") {
                            throw UnsupportedOperationException()
                        }
                    }
            },
        ),
    ),
) {
    @Suppress("UNCHECKED_CAST")
    override fun assert(result: ExecutionResult, incrementalResults: List<DelayedIncrementalPartialResult>?) {
        val data = result.getData<JsonMap>()
        val schema = data.getValue("__schema") as JsonMap
        val types = schema.getValue("types") as List<JsonMap>

        fun getFieldNames(typeName: String): Set<String> {
            val type = types.single { it["name"] == typeName }
            val fields = type.getValue("fields") as List<JsonMap>
            return fields.mapTo(mutableSetOf()) {
                it.getValue("name") as String
            }
        }

        val queryFields = getFieldNames("Query")
        val issueFields = getFieldNames("Issue")

        assertEquals(setOf("issueById", "echo"), queryFields)
        assertEquals(setOf("id"), issueFields)
    }
}
