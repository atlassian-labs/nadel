// @formatter:off
package graphql.nadel.tests.next.fixtures.hydration.defer

import graphql.nadel.tests.next.ExpectedNadelResult
import graphql.nadel.tests.next.ExpectedServiceCall
import graphql.nadel.tests.next.TestSnapshot
import graphql.nadel.tests.next.listOfJsonStrings
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.listOf

private suspend fun main() {
    graphql.nadel.tests.next.update<HydrationDeferInListTest>()
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class HydrationDeferInListTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query {
     *   issueByKey(key: "GQLGW-2") { # Not a list
     *     key
     *     ... @defer {
     *       assignee {
     *         name
     *       }
     *     }
     *     related { # Is a list
     *       ... @defer {
     *         assignee {
     *           name
     *         }
     *       }
     *     }
     *   }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {}
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   issueByKey(key: "GQLGW-2") {
                |     key
                |     hydration__assignee__assigneeId: assigneeId
                |     __typename__hydration__assignee: __typename
                |     related {
                |       hydration__assignee__assigneeId: assigneeId
                |       __typename__hydration__assignee: __typename
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "issueByKey": {
                |       "key": "GQLGW-2",
                |       "hydration__assignee__assigneeId": "ari:cloud:identity::user/2",
                |       "__typename__hydration__assignee": "Issue",
                |       "related": [
                |         {
                |           "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |           "__typename__hydration__assignee": "Issue"
                |         }
                |       ]
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/2") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Tom"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "issueByKey": {
     *       "key": "GQLGW-2",
     *       "related": [
     *         {
     *           "assignee": {
     *             "name": "Frank"
     *           }
     *         }
     *       ],
     *       "assignee": {
     *         "name": "Tom"
     *       }
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "issueByKey": {
            |       "key": "GQLGW-2",
            |       "related": [
            |         {}
            |       ]
            |     }
            |   },
            |   "hasNext": true
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
                """
                | {
                |   "hasNext": false,
                |   "incremental": [
                |     {
                |       "path": [
                |         "issueByKey",
                |         "related",
                |         0
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
                """
                | {
                |   "hasNext": true,
                |   "incremental": [
                |     {
                |       "path": [
                |         "issueByKey"
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Tom"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class HydrationDeferInListTwoDimensionsTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query {
     *   issueGroups {
     *     key
     *     ... @defer {
     *       assignee {
     *         name
     *      }
     *     }
     *   }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {}
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   issueGroups {
                |     key
                |     hydration__assignee__assigneeId: assigneeId
                |     __typename__hydration__assignee: __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "issueGroups": [
                |       [
                |         {
                |           "key": "GQLGW-1",
                |           "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |           "__typename__hydration__assignee": "Issue"
                |         },
                |         {
                |           "key": "GQLGW-3",
                |           "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |           "__typename__hydration__assignee": "Issue"
                |         }
                |       ],
                |       [
                |         {
                |           "key": "GQLGW-2",
                |           "hydration__assignee__assigneeId": "ari:cloud:identity::user/2",
                |           "__typename__hydration__assignee": "Issue"
                |         },
                |         {
                |           "key": "GQLGW-4",
                |           "hydration__assignee__assigneeId": "ari:cloud:identity::user/3",
                |           "__typename__hydration__assignee": "Issue"
                |         }
                |       ]
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/2") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Tom"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/3") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Lin"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "issueGroups": [
     *       [
     *         {
     *           "key": "GQLGW-1",
     *           "assignee": {
     *             "name": "Frank"
     *           }
     *         },
     *         {
     *           "key": "GQLGW-3",
     *           "assignee": {
     *             "name": "Frank"
     *           }
     *         }
     *       ],
     *       [
     *         {
     *           "key": "GQLGW-2",
     *           "assignee": {
     *             "name": "Tom"
     *           }
     *         },
     *         {
     *           "key": "GQLGW-4",
     *           "assignee": {
     *             "name": "Lin"
     *           }
     *         }
     *       ]
     *     ]
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "issueGroups": [
            |       [
            |         {
            |           "key": "GQLGW-1"
            |         },
            |         {
            |           "key": "GQLGW-3"
            |         }
            |       ],
            |       [
            |         {
            |           "key": "GQLGW-2"
            |         },
            |         {
            |           "key": "GQLGW-4"
            |         }
            |       ]
            |     ]
            |   },
            |   "hasNext": true
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
                """
                | {
                |   "hasNext": false,
                |   "incremental": [
                |     {
                |       "path": [
                |         "issueGroups",
                |         0,
                |         0
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issueGroups",
                |         0,
                |         1
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issueGroups",
                |         1,
                |         0
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Tom"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issueGroups",
                |         1,
                |         1
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Lin"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class HydrationDeferInListTopLevelTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query {
     *   issues { # List
     *     key
     *     ... @defer {
     *       assignee {
     *         name
     *       }
     *     }
     *   }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {}
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   issues {
                |     key
                |     hydration__assignee__assigneeId: assigneeId
                |     __typename__hydration__assignee: __typename
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "issues": [
                |       {
                |         "key": "GQLGW-1",
                |         "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |         "__typename__hydration__assignee": "Issue"
                |       },
                |       {
                |         "key": "GQLGW-2",
                |         "hydration__assignee__assigneeId": "ari:cloud:identity::user/2",
                |         "__typename__hydration__assignee": "Issue"
                |       },
                |       {
                |         "key": "GQLGW-3",
                |         "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |         "__typename__hydration__assignee": "Issue"
                |       },
                |       {
                |         "key": "GQLGW-4",
                |         "hydration__assignee__assigneeId": "ari:cloud:identity::user/3",
                |         "__typename__hydration__assignee": "Issue"
                |       }
                |     ]
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/2") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Tom"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/3") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Lin"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "issues": [
     *       {
     *         "key": "GQLGW-1",
     *         "assignee": {
     *           "name": "Frank"
     *         }
     *       },
     *       {
     *         "key": "GQLGW-2",
     *         "assignee": {
     *           "name": "Tom"
     *         }
     *       },
     *       {
     *         "key": "GQLGW-3",
     *         "assignee": {
     *           "name": "Frank"
     *         }
     *       },
     *       {
     *         "key": "GQLGW-4",
     *         "assignee": {
     *           "name": "Lin"
     *         }
     *       }
     *     ]
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "issues": [
            |       {
            |         "key": "GQLGW-1"
            |       },
            |       {
            |         "key": "GQLGW-2"
            |       },
            |       {
            |         "key": "GQLGW-3"
            |       },
            |       {
            |         "key": "GQLGW-4"
            |       }
            |     ]
            |   },
            |   "hasNext": true
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
                """
                | {
                |   "hasNext": false,
                |   "incremental": [
                |     {
                |       "path": [
                |         "issues",
                |         0
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issues",
                |         1
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Tom"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issues",
                |         2
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     },
                |     {
                |       "path": [
                |         "issues",
                |         3
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Lin"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}

/**
 * This class is generated. Do NOT modify.
 *
 * Refer to [graphql.nadel.tests.next.UpdateTestSnapshots]
 */
@Suppress("unused")
public class HydrationDeferInListNestedTestSnapshot : TestSnapshot() {
    /**
     * Query
     *
     * ```graphql
     * query {
     *   issueByKey(key: "GQLGW-3") { # Not a list
     *     key
     *     related { # Is a list
     *       parent { # Not a list
     *         ... @defer {
     *           assignee {
     *             name
     *           }
     *         }
     *       }
     *     }
     *   }
     * }
     * ```
     *
     * Variables
     *
     * ```json
     * {}
     * ```
     */
    override val calls: List<ExpectedServiceCall> = listOf(
            ExpectedServiceCall(
                service = "issues",
                query = """
                | {
                |   issueByKey(key: "GQLGW-3") {
                |     key
                |     related {
                |       parent {
                |         hydration__assignee__assigneeId: assigneeId
                |         __typename__hydration__assignee: __typename
                |       }
                |     }
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "issueByKey": {
                |       "key": "GQLGW-3",
                |       "related": [
                |         {
                |           "parent": null
                |         },
                |         {
                |           "parent": {
                |             "hydration__assignee__assigneeId": "ari:cloud:identity::user/1",
                |             "__typename__hydration__assignee": "Issue"
                |           }
                |         }
                |       ]
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
            ExpectedServiceCall(
                service = "users",
                query = """
                | {
                |   userById(id: "ari:cloud:identity::user/1") {
                |     name
                |   }
                | }
                """.trimMargin(),
                variables = "{}",
                result = """
                | {
                |   "data": {
                |     "userById": {
                |       "name": "Frank"
                |     }
                |   }
                | }
                """.trimMargin(),
                delayedResults = listOfJsonStrings(
                ),
            ),
        )

    /**
     * ```json
     * {
     *   "data": {
     *     "issueByKey": {
     *       "key": "GQLGW-3",
     *       "related": [
     *         {
     *           "parent": null
     *         },
     *         {
     *           "parent": {
     *             "assignee": {
     *               "name": "Frank"
     *             }
     *           }
     *         }
     *       ]
     *     }
     *   }
     * }
     * ```
     */
    override val result: ExpectedNadelResult = ExpectedNadelResult(
            result = """
            | {
            |   "data": {
            |     "issueByKey": {
            |       "key": "GQLGW-3",
            |       "related": [
            |         {
            |           "parent": null
            |         },
            |         {
            |           "parent": {}
            |         }
            |       ]
            |     }
            |   },
            |   "hasNext": true
            | }
            """.trimMargin(),
            delayedResults = listOfJsonStrings(
                """
                | {
                |   "hasNext": false,
                |   "incremental": [
                |     {
                |       "path": [
                |         "issueByKey",
                |         "related",
                |         1,
                |         "parent"
                |       ],
                |       "data": {
                |         "assignee": {
                |           "name": "Frank"
                |         }
                |       }
                |     }
                |   ]
                | }
                """.trimMargin(),
            ),
        )
}
