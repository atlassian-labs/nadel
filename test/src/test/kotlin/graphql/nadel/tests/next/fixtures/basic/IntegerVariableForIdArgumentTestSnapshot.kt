package graphql.nadel.tests.next.fixtures.basic

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings

private suspend fun main() {
    graphql.nadel.tests.next.update<IntegerVariableForIdArgumentTest>()
}

@Suppress("unused")
class IntegerVariableForIdArgumentTestSnapshot : TestSnapshot() {
    override val calls: List<ExpectedServiceCall> = listOf(
        ExpectedServiceCall(
            service = "echo",
            query = """
                | query IntegerId(${'$'}v0: ID!) {
                |   echo(id: ${'$'}v0)
                | }
            """.trimMargin(),
            variables = """
                | {
                |   "v0": "123"
                | }
            """.trimMargin(),
            result = """
                | {
                |   "data": {
                |     "echo": "123"
                |   }
                | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(),
        ),
    )

    override val result: ExpectedNadelResult = ExpectedNadelResult(
        result = """
            | {
            |   "data": {
            |     "echo": "123"
            |   }
            | }
        """.trimMargin(),
        delayedResults = listOfJsonStrings(),
    )
}
