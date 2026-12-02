package graphql.nadel.query

import graphql.GraphQLContext
import graphql.parser.Parser
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class NadelOperationFactoryTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            type Query {
                items: [Item]
            }

            interface Item {
                id: ID
                name: String
            }

            interface Subset implements Item {
                id: ID
                name: String
            }

            type A implements Item & Subset {
                id: ID
                name: String
            }

            type B implements Item & Subset {
                id: ID
                name: String
            }

            type C implements Item {
                id: ID
                name: String
            }
        """.trimIndent(),
    )

    @Test
    fun `unrestricted occurrences prevent narrowing by additional fragments`() {
        // Given
        val query = """
            {
                items {
                    id
                    name
                    ... on Subset {
                        id
                        name
                    }
                    ... on Subset {
                        id
                        name
                    }
                }
            }
        """.trimIndent()

        // When
        val children = factory(query).parse().topLevelFields.single().children.values.flatten()

        // Then
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals(listOf(false, false), children.map { it.narrowedObjectTypeNames })
        assertEquals(List(2) { setOf("A", "B", "C") }, children.map { it.objectTypeNames })
    }

    @Test
    fun `repeated narrowed condition groups preserve narrowed sibling fields`() {
        // Given
        val query = """
            {
                items {
                    ... on Subset {
                        id
                        name
                    }
                    ... on Subset {
                        name
                        id
                    }
                }
            }
        """.trimIndent()

        // When
        val children = factory(query).parse().topLevelFields.single().children.values.flatten()

        // Then
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
        assertEquals(List(2) { setOf("A", "B") }, children.map { it.objectTypeNames })
    }

    @Test
    fun `repeated full coverage condition groups preserve false cached answers`() {
        // Given
        val query = """
            {
                items {
                    ... on Item {
                        id
                        name
                    }
                    ... on Item {
                        name
                        id
                    }
                }
            }
        """.trimIndent()
        val factory = factory(query)

        // When
        val first = factory.parse()
        val second = factory.parse()
        val children = second.topLevelFields.single().children.values.flatten()

        // Then
        assertEquals(first, second)
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals(listOf(false, false), children.map { it.narrowedObjectTypeNames })
        assertEquals(List(2) { setOf("A", "B", "C") }, children.map { it.objectTypeNames })
    }

    @Test
    fun `sibling fragments keep stable type conditions across repeated parses`() {
        // Given
        val query = """
            {
                items {
                    ... on Subset {
                        id
                    }
                    ... on C {
                        name
                    }
                }
            }
        """.trimIndent()
        val factory = factory(query)

        // When
        val first = factory.parse()
        val second = factory.parse()
        val children = second.topLevelFields.single().children.values.flatten()

        // Then
        assertEquals(first, second)
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals(listOf(setOf("A", "B"), setOf("C")), children.map { it.objectTypeNames })
        assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
    }

    @Test
    fun `named deferred fragments keep their original type scope after visiting siblings`() {
        // Given
        val query = """
            {
                items {
                    ...Narrowed @defer(label: "subset")
                    ... on C {
                        name
                    }
                }
            }

            fragment Narrowed on Subset {
                id
            }
        """.trimIndent()

        // When
        val children = factory(query).parse().topLevelFields.single().children.values.flatten()
        val deferred = children.first().deferredExecutions.single()

        // Then
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals("subset", deferred.label)
        assertEquals(setOf("A", "B"), deferred.objectTypeConditions.mapTo(LinkedHashSet()) { it.name })
        assertEquals(emptySet(), children.last().deferredExecutions)
    }

    @TestFactory
    fun `inline fragments without a type condition preserve sibling predicates`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val show: Boolean,
            val expected: List<String>,
        )

        fun execute(testCase: TestCase) {
            // Given
            val query = """
                query(${'$'}show: Boolean!) {
                    items {
                        ... @include(if: ${'$'}show) {
                            ... on Subset {
                                id
                            }
                        }
                        name
                    }
                }
            """.trimIndent()
            val operation = factory(query).parse()

            // When
            val fields = operation.makeLegacyExecutable(mapOf("show" to testCase.show), GraphQLContext.getDefault(), Locale.ROOT)
                .topLevelFields.single().children

            // Then
            assertEquals(testCase.expected, fields.map { it.fieldName })
            assertEquals(listOf("A", "B", "C"), fields.single { it.fieldName == "name" }.objectTypeNames.toList())
        }

        return listOf(
            TestCase(name = "included fragment", show = true, expected = listOf("id", "name")),
            TestCase(name = "excluded fragment", show = false, expected = listOf("name")),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `argument definitions stay scoped to their declaring field`() {
        // Given
        val schema = SchemaGenerator.createdMockedSchema(
            """
                type Query {
                    a: A
                    b: B
                }

                type A {
                    echo(value: Int): String
                }

                type B {
                    echo(value: String): String
                }
            """.trimIndent(),
        )
        val document = Parser().parseDocument(
            """
                {
                    a {
                        echo(value: 7)
                    }
                    b {
                        echo(value: "seven")
                    }
                }
            """.trimIndent(),
        )

        // When
        val fields = NadelOperationFactory(schema, document, null, 100, 10, true, null).parse().topLevelFields.map {
            it.children.values.flatten().single()
        }

        // Then
        assertEquals(listOf(schema.getType("Int"), schema.getType("String")), fields.map { it.arguments.getValue("value").argumentDef.type })
    }

    @Test
    fun `cached possible types remain complete across different intersections`() {
        // Given
        val query = """
            {
                items {
                    ... on A {
                        ... on Subset {
                            id
                        }
                    }
                    ... on B {
                        ... on Subset {
                            name
                        }
                    }
                }
            }
        """.trimIndent()
        val factory = factory(query)

        // When
        val first = factory.parse()
        val second = factory.parse()
        val children = second.topLevelFields.single().children.values.flatten()

        // Then
        assertEquals(first, second)
        assertEquals(listOf("id", "name"), children.map { it.fieldName })
        assertEquals(listOf(setOf("A"), setOf("B")), children.map { it.objectTypeNames })
        assertEquals(listOf(true, true), children.map { it.narrowedObjectTypeNames })
    }

    private fun factory(query: String): NadelOperationFactory {
        return NadelOperationFactory(
            schema = schema,
            document = Parser().parseDocument(query),
            operationName = null,
            maxFieldCount = 100,
            maxDepthCount = 10,
            deferSupport = true,
            cache = null,
        )
    }
}
