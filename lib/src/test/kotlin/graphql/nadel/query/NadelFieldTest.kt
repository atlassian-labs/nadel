package graphql.nadel.query

import graphql.language.Argument
import graphql.language.Field
import graphql.language.OperationDefinition
import graphql.language.StringValue
import graphql.language.TypeName
import graphql.language.VariableDefinition
import graphql.language.VariableReference
import graphql.nadel.engine.util.getField
import graphql.nadel.query.argument.NadelArgument
import graphql.normalized.NormalizedInputValue
import graphql.parser.Parser
import graphql.schema.GraphQLSchema
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class NadelFieldTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            type Query { node: Node }
            interface Node { id: ID! }
            type A implements Node { id: ID! config: Config }
            type B implements Node { id: ID! config: Config }
            type Config { id: ID! name: String }
        """.trimIndent(),
    )

    @Test
    fun `type and child ordering do not affect equality or hashing`() {
        // Given
        val config = config()
        val first = config.copy(objectTypeNames = linkedSetOf("A", "B"))
        val second = first.copy(
            objectTypeNames = linkedSetOf("B", "A"),
            children = first.children.toList().reversed().toMap(LinkedHashMap()),
        )

        // When
        val lookup = hashMapOf(first to "matched")[second]

        // Then
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals("matched", lookup)
        assertEquals(listOf("A", "B"), first.objectTypeNames.toList())
        assertEquals(listOf("B", "A"), second.objectTypeNames.toList())
        assertEquals(listOf("id", "name"), first.children.values.flatten().map { it.resultKey })
        assertEquals(listOf("name", "id"), second.children.values.flatten().map { it.resultKey })
    }

    @Test
    fun `schema and variable definitions do not affect equality or hashing at any depth`() {
        // Given
        val first = node(config())
        val otherSchema = schema.transform { }
        val otherDefinitions = object : HashMap<String, VariableDefinition>() {
            override fun hashCode(): Int = error("Variable definitions must not be hashed")

            override fun equals(other: Any?): Boolean = error("Variable definitions must not be compared")
        }
        otherDefinitions["unused"] = VariableDefinition("unused", TypeName("String"))
        fun copyWithModifiedSchemaAndVariableDefinitions(field: NadelField): NadelField {
            return field.copy(
                schema = otherSchema,
                variableDefinitions = otherDefinitions,
                children = field.children.mapValues { (_, fields) ->
                    fields.mapTo(LinkedHashSet(), ::copyWithModifiedSchemaAndVariableDefinitions)
                },
            )
        }
        val second = copyWithModifiedSchemaAndVariableDefinitions(first)

        // When
        val lookup = hashMapOf(first to "matched")[second]

        // Then
        assertNotSame(first.schema, second.schema)
        assertEquals(first, second)
        assertEquals(second, first)
        assertEquals(first.hashCode(), second.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `different cached hashes skip property comparison`() {
        // Given
        val config = config()
        val typeNames = object : LinkedHashSet<String>(config.objectTypeNames) {
            var equalityCalls = 0

            override fun equals(other: Any?): Boolean {
                equalityCalls++
                return super.equals(other)
            }
        }
        val first = config.copy(objectTypeNames = typeNames)
        val second = config.copy(level = config.level + 1)

        // When
        val equal = first == second

        // Then
        assertNotEquals(first.hashCode(), second.hashCode())
        assertEquals(false, equal)
        assertEquals(0, typeNames.equalityCalls)
    }

    @Test
    fun `hash collisions do not make different children equal`() {
        // Given
        val config = config(children = listOf(leaf("id")))
        val child = config.children.values.flatten().single()
        val firstChild = child.copy(alias = "Aa")
        val secondChild = child.copy(alias = "BB")
        val first = config.copy(children = mapOf(firstChild.resultKey to setOf(firstChild)))
        val second = config.copy(children = mapOf(secondChild.resultKey to setOf(secondChild)))

        // When
        val lookup = hashMapOf(first to "first", second to "second")

        // Then
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, second)
        assertEquals(2, lookup.size)
        assertEquals("first", lookup[first])
        assertEquals("second", lookup[second])
    }

    @Test
    fun `field hashes are computed once and reused by parents`() {
        // Given
        val config = config()
        val children = object : AbstractMap<String, Set<NadelField>>() {
            var entrySetReads = 0

            override val entries: Set<Map.Entry<String, Set<NadelField>>>
                get() {
                    entrySetReads++
                    return config.children.entries
                }
        }
        val field = config.copy(children = children)

        // When
        val firstHash = field.hashCode()
        val secondHash = field.hashCode()
        val parent = node(field)
        val lookup = hashMapOf(parent to "matched")[parent]

        // Then
        assertEquals(firstHash, secondHash)
        assertEquals(1, children.entrySetReads)
        assertEquals("matched", lookup)
    }

    @Test
    fun `copies recompute the hash from updated properties`() {
        // Given
        val original = config()
        val expected = config(alias = "renamed")

        // When
        val copy = original.copy(alias = "renamed")
        val lookup = hashMapOf(copy to "matched")[expected]

        // Then
        assertNotEquals(original, copy)
        assertEquals(expected, copy)
        assertEquals(expected.hashCode(), copy.hashCode())
        assertEquals("matched", lookup)
    }

    @Test
    fun `deferred type accumulation does not affect the cached hash`() {
        // Given
        val execution = NadelDeferExecution(
            label = "details",
            objectTypeConditions = mutableSetOf(schema.getObjectType("A")),
            includeDependsOn = NadelIncludeDependsOn.True,
        )
        val field = config().copy(deferredExecutions = setOf(execution))
        val parent = node(field)
        val originalHash = field.hashCode()
        val parentHash = parent.hashCode()

        // When
        execution.objectTypeConditions.add(schema.getObjectType("B"))
        val copy = field.copy()

        // Then
        assertEquals(field, copy)
        assertEquals(originalHash, field.hashCode())
        assertEquals(originalHash, copy.hashCode())
        assertEquals(parentHash, parent.hashCode())
        assertEquals(listOf("A", "B"), execution.objectTypeConditions.map { it.name })
    }

    @Test
    fun `object type conditions affect field equality`() {
        // Given
        val first = config()
        val second = first.copy(objectTypeNames = setOf("B"))

        // When
        val equals = first == second

        // Then
        assertEquals(false, equals)
    }

    @Test
    fun `result key uses the alias when present`() {
        // Given
        val field = config()
        val aliasedField = config(alias = "settings")

        // When
        val keys = field.resultKey to aliasedField.resultKey

        // Then
        assertEquals("config" to "settings", keys)
    }

    @Nested
    inner class Materialization {
        private val schema = SchemaGenerator.createdMockedSchema(
            """
                directive @defer(if: Boolean, label: String) on FRAGMENT_SPREAD | INLINE_FRAGMENT
                type Query { node: Node, echo(value: String, optional: String): String }
                interface Node { config: Config }
                type A implements Node { config: Config }
                type B implements Node { config: Config }
                type Config { id: ID, name: String }
            """.trimIndent(),
        )

        @Test
        fun `legacy materialization preserves field details ordering and parent references`() {
            // Given
            setQuery("{ root: node { details: config { display: name id } } }")
            val config = field(
                "B", "config", 2,
                alias = "details",
                objectTypeNames = linkedSetOf("B", "A"),
                children = listOf(field("Config", "name", 3, alias = "display"), field("Config", "id", 3)),
            )
            val template = rootField(children = listOf(config))

            // When
            val root = assertNotNull(template.makeLegacyExecutable(emptyMap()))
            val executableConfig = root.children.single()

            // Then
            assertEquals("node", root.fieldName)
            assertEquals("root", root.alias)
            assertEquals("root", root.resultKey)
            assertEquals(1, root.level)
            assertNull(root.parent)
            assertEquals(listOf("B", "A"), executableConfig.objectTypeNames.toList())
            assertEquals("config", executableConfig.fieldName)
            assertEquals("details", executableConfig.alias)
            assertEquals(2, executableConfig.level)
            assertSame(root, executableConfig.parent)
            assertEquals(listOf("display", "id"), executableConfig.children.map { it.resultKey })
            assertEquals(listOf("name", "id"), executableConfig.children.map { it.fieldName })
            assertEquals(listOf(3, 3), executableConfig.children.map { it.level })
            assertEquals(listOf("root", "details", "display"), executableConfig.children.first().listOfResultKeys)
            executableConfig.children.forEach { assertSame(executableConfig, it.parent) }
        }

        @TestFactory
        fun `legacy materialization normalizes variables defaults missing arguments and nulls`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Any?>,
                val expected: NormalizedInputValue,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery("query(\$value: String = \"default\", \$optional: String) { echo(value: \$value, optional: \$optional) }",
                )
                val template = rootField()

                // When
                val executable = assertNotNull(template.makeLegacyExecutable(testCase.variables))

                // Then
                assertEquals(mapOf("value" to testCase.expected), executable.normalizedArguments)
                assertEquals(emptyList(), executable.children)
            }

            return listOf(
                TestCase(
                    name = "variable default and missing optional argument",
                    variables = emptyMap(),
                    expected = NormalizedInputValue("String", StringValue("default")),
                ),
                TestCase(
                    name = "supplied variable and missing optional argument",
                    variables = mapOf("value" to "supplied"),
                    expected = NormalizedInputValue("String", StringValue("supplied")),
                ),
                TestCase(
                    name = "explicit null and missing optional argument",
                    variables = mapOf("value" to null),
                    expected = NormalizedInputValue("String", null),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @TestFactory
        fun `legacy materialization excludes fields using include and skip variables`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val include: Boolean,
                val skip: Boolean,
                val expected: String?,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery("query(\$include: Boolean!, \$skip: Boolean!) { echo }")
                val condition = NadelIncludeDependsOn.And(condition("include"), condition("skip", truthy = false))
                val template = rootField(include = condition)

                // When
                val executable = template.makeLegacyExecutable(mapOf("include" to testCase.include, "skip" to testCase.skip))

                // Then
                if (testCase.expected == null) {
                    assertNull(executable)
                } else {
                    assertEquals(testCase.expected, assertNotNull(executable).fieldName)
                }
            }

            return listOf(
                TestCase(
                    name = "excluded",
                    include = false,
                    skip = false,
                    expected = null,
                ),
                TestCase(
                    name = "skipped",
                    include = true,
                    skip = true,
                    expected = null,
                ),
                TestCase(
                    name = "included",
                    include = true,
                    skip = false,
                    expected = "echo",
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @TestFactory
        fun `legacy materialization filters children and adds a placeholder when all are excluded`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val variables: Map<String, Boolean>,
                val expected: List<String>,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery("query(\$includeName: Boolean!, \$skipId: Boolean!) { node { config { name id } } }",
                )
                val config = field(
                    "A", "config", 2,
                    objectTypeNames = linkedSetOf("A", "B"),
                    children = listOf(
                        field("Config", "name", 3, include = condition("includeName")),
                        field("Config", "id", 3, include = condition("skipId", truthy = false)),
                    ),
                )
                val template = rootField(children = listOf(config))

                // When
                val executable = assertNotNull(template.makeLegacyExecutable(testCase.variables))

                // Then
                val executableConfig = executable.children.single()
                assertEquals(testCase.expected, executableConfig.children.map { it.fieldName })
                executableConfig.children.forEach { assertSame(executableConfig, it.parent) }
                if (testCase.expected == listOf("__typename")) {
                    val placeholder = executableConfig.children.single()
                    assertEquals(NadelField.placeholderTypenameField, placeholder.alias)
                    assertEquals(setOf("Config"), placeholder.objectTypeNames)
                    assertEquals(3, placeholder.level)
                }
            }

            return listOf(
                TestCase(
                    name = "all children excluded",
                    variables = mapOf("includeName" to false, "skipId" to true),
                    expected = listOf("__typename"),
                ),
                TestCase(
                    name = "one child included",
                    variables = mapOf("includeName" to false, "skipId" to false),
                    expected = listOf("id"),
                ),
                TestCase(
                    name = "all children included",
                    variables = mapOf("includeName" to true, "skipId" to false),
                    expected = listOf("name", "id"),
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `legacy materialization preserves placeholders already in the template`() {
            // Given
            setQuery("{ node { config { __typename } } }")
            val placeholder = NadelField.makeTypeNameField(schema, setOf("Config"), NadelField.placeholderTypenameField, 3)
            val config = field("A", "config", 2, objectTypeNames = setOf("A", "B"), children = listOf(placeholder))
            val template = rootField(children = listOf(config))

            // When
            val root = assertNotNull(template.makeLegacyExecutable(emptyMap()))

            // Then
            val executableConfig = root.children.single()
            val executablePlaceholder = executableConfig.children.single()
            assertEquals("__typename", executablePlaceholder.fieldName)
            assertEquals(NadelField.placeholderTypenameField, executablePlaceholder.resultKey)
            assertEquals(setOf("Config"), executablePlaceholder.objectTypeNames)
            assertEquals(3, executablePlaceholder.level)
            assertSame(executableConfig, executablePlaceholder.parent)
        }

        @TestFactory
        fun `legacy materialization evaluates defer conditions and preserves shared execution identity`(): List<DynamicTest> {
            data class TestCase(
                val name: String,
                val defer: Boolean,
                val expectedCount: Int,
            )

            fun execute(testCase: TestCase) {
                // Given
                setQuery("query(\$defer: Boolean!) { node { config { id name } } }")
                val execution = NadelDeferExecution(
                    "details", linkedSetOf(schema.getObjectType("Config")), condition("defer"),
                )
                val config = field(
                    "A", "config", 2,
                    children = listOf("id", "name").map {
                        field("Config", it, 3, deferredExecutions = setOf(execution))
                    },
                )
                val template = rootField(children = listOf(config))

                // When
                val executable = assertNotNull(template.makeLegacyExecutable(mapOf("defer" to testCase.defer)))

                // Then
                val fields = executable.children.single().children
                assertEquals(listOf(testCase.expectedCount, testCase.expectedCount), fields.map { it.deferredExecutions.size })
                if (testCase.expectedCount == 1) {
                    val execution = fields.first().deferredExecutions.single()
                    assertEquals("details", execution.label)
                    assertEquals(setOf("Config"), execution.possibleTypes.map { it.name }.toSet())
                    assertSame(execution, fields.last().deferredExecutions.single())
                }
            }

            return listOf(
                TestCase(
                    name = "deferred",
                    defer = true,
                    expectedCount = 1,
                ),
                TestCase(
                    name = "immediate",
                    defer = false,
                    expectedCount = 0,
                ),
            ).map { testCase ->
                DynamicTest.dynamicTest(testCase.name) {
                    execute(testCase)
                }
            }
        }

        @Test
        fun `legacy materializations have independent mutable trees`() {
            // Given
            setQuery("{ node { config { id name } } }")
            val config = field(
                "A", "config", 2,
                objectTypeNames = linkedSetOf("A", "B"),
                children = listOf(field("Config", "id", 3), field("Config", "name", 3)),
            )
            val template = rootField(children = listOf(config))

            // When
            val first = assertNotNull(template.makeLegacyExecutable(emptyMap()))
            val second = assertNotNull(template.makeLegacyExecutable(emptyMap()))
            val firstConfig = first.children.single()
            val secondConfig = second.children.single()
            firstConfig.objectTypeNames.clear()
            first.clearChildren()

            // Then
            assertNotSame(first, second)
            assertNotSame(firstConfig, secondConfig)
            assertEquals(setOf("A", "B"), secondConfig.objectTypeNames)
            assertEquals(listOf("config"), second.children.map { it.fieldName })
            assertEquals(listOf("id", "name"), secondConfig.children.map { it.fieldName })
            assertSame(second, secondConfig.parent)
            assertEquals(setOf("A", "B"), template.children.values.flatten().single().objectTypeNames)
            assertEquals(listOf("config"), assertNotNull(template.makeLegacyExecutable(emptyMap())).children.map { it.fieldName })
        }

        private lateinit var definition: OperationDefinition
        private var variableDefinitions = emptyMap<String, VariableDefinition>()

        private fun setQuery(query: String) {
            definition = Parser.parse(query).getDefinitionsOfType(OperationDefinition::class.java).single()
            variableDefinitions = definition.variableDefinitions.associateBy { it.name }
        }

        private fun field(
            parentType: String,
            fieldName: String,
            level: Int,
            alias: String? = null,
            arguments: List<Argument> = emptyList(),
            children: List<NadelField> = emptyList(),
            objectTypeNames: Set<String> = setOf(parentType),
            narrowedObjectTypeNames: Boolean = false,
            include: NadelIncludeDependsOn = NadelIncludeDependsOn.True,
            deferredExecutions: Set<NadelDeferExecution> = emptySet(),
        ): NadelField {
            val definition = schema.getField(schema.getObjectType(parentType), fieldName)!!
            return NadelField(
                schema = schema,
                variableDefinitions = variableDefinitions,
                objectTypeNames = objectTypeNames,
                narrowedObjectTypeNames = narrowedObjectTypeNames,
                fieldName = fieldName,
                alias = alias,
                arguments = arguments.associate { argument ->
                    argument.name to NadelArgument.from(argument, definition.getArgument(argument.name)!!, variableDefinitions)
                },
                children = children.groupBy { it.resultKey }.mapValues { (_, fields) -> fields.toSet() },
                include = include,
                deferredExecutions = deferredExecutions,
                level = level,
                deferredExecutionConditions = emptyMap(),
            )
        }

        private fun rootField(
            children: List<NadelField> = emptyList(),
            include: NadelIncludeDependsOn = NadelIncludeDependsOn.True,
        ): NadelField {
            val selection = definition.selectionSet.getSelectionsOfType(Field::class.java).single()
            return field(
                parentType = schema.queryType.name,
                fieldName = selection.name,
                level = 1,
                alias = selection.alias,
                arguments = selection.arguments,
                children = children,
                include = include,
            )
        }

        private fun condition(variable: String, truthy: Boolean = true): NadelIncludeDependsOn {
            return NadelIncludeDependsOn.from(VariableReference(variable), truthy, variableDefinitions)
        }
    }

    private fun config(
        alias: String? = null,
        children: List<NadelField> = listOf(leaf("id"), leaf("name")),
    ): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("A"),
            narrowedObjectTypeNames = true,
            fieldName = "config",
            alias = alias,
            arguments = emptyMap(),
            children = children.associate { it.resultKey to setOf(it) },
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 2,
            deferredExecutionConditions = emptyMap(),
        )
    }

    private fun leaf(fieldName: String): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("Config"),
            narrowedObjectTypeNames = false,
            fieldName = fieldName,
            alias = null,
            arguments = emptyMap(),
            children = emptyMap(),
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 3,
            deferredExecutionConditions = emptyMap(),
        )
    }

    private fun node(config: NadelField): NadelField {
        return NadelField(
            schema = schema,
            variableDefinitions = emptyMap(),
            objectTypeNames = setOf("Query"),
            narrowedObjectTypeNames = false,
            fieldName = "node",
            alias = null,
            arguments = emptyMap(),
            children = mapOf(config.resultKey to setOf(config)),
            include = NadelIncludeDependsOn.True,
            deferredExecutions = emptySet(),
            level = 1,
            deferredExecutionConditions = emptyMap(),
        )
    }
}
