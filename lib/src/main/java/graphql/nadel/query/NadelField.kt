package graphql.nadel.query

import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.VariableDefinition
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.engine.util.alsoIf
import graphql.nadel.engine.util.fastAll
import graphql.nadel.engine.util.fastAny
import graphql.nadel.engine.util.fastForEach
import graphql.nadel.engine.util.fastMapValuesNotNull
import graphql.nadel.query.argument.NadelArgument
import graphql.normalized.ExecutableNormalizedField
import graphql.schema.GraphQLSchema

data class NadelField(
    val schema: GraphQLSchema,
    val variableDefinitions: Map<String, VariableDefinition>,

    val objectTypeNames: Set<String>,
    val narrowedObjectTypeNames: Boolean,
    val fieldName: String,
    val alias: String?,
    val arguments: Map<String, NadelArgument>,
    val children: Map<String, Set<NadelField>>,
    val include: NadelIncludeDependsOn,
    val deferredExecutions: Set<NadelDeferExecution>,
    val level: Int,
    @Deprecated("Legacy defer compatibility only")
    private val deferredExecutionConditions: Map<NadelDeferExecution, NadelIncludeDependsOn>,
) {
    internal val mergeHashCode = calculateMergeHashCode()

    private val hash = 31 * mergeHashCode + objectTypeNames.hashCode()

    private val objectTypeNameList = objectTypeNames.toList()

    val resultKey: String
        get() = alias ?: fieldName

    fun makeLegacyExecutable(variables: JsonMap): ExecutableNormalizedField? {
        return makeLegacyExecutable(variables) { _, _ -> }
    }

    internal fun makeLegacyExecutable(
        variables: JsonMap,
        onMaterialized: (NadelField, ExecutableNormalizedField) -> Unit,
    ): ExecutableNormalizedField? {
        if (!include.evaluate(variables)) {
            return null
        }

        return ExecutableNormalizedField.newNormalizedField()
            .objectTypeNames(objectTypeNameList)
            .fieldName(fieldName)
            .alias(alias)
            .level(level)
            .alsoIf(arguments.isNotEmpty()) { builder ->
                builder.normalizedArguments(
                    arguments.fastMapValuesNotNull { (_, arg) ->
                        arg.makeExecutable(variables)
                    },
                )
            }
            .alsoIf(children.isNotEmpty()) { builder ->
                builder.children(makeLegacyExecutableChildren(variables, onMaterialized))
            }
            .alsoIf(deferredExecutions.isNotEmpty()) { builder ->
                builder.deferredExecutions(
                    deferredExecutions.mapNotNullTo(LinkedHashSet()) {
                        if (deferredExecutionConditions[it]?.evaluate(variables) == false) {
                            null
                        } else {
                            it.makeExecutable(variables)
                        }
                    },
                )
            }
            .build()
            .also { self ->
                self.children.fastForEach { child ->
                    child.replaceParent(self)
                }
                onMaterialized(this, self)
            }
    }

    private fun makeLegacyExecutableChildren(
        variables: JsonMap,
        onMaterialized: (NadelField, ExecutableNormalizedField) -> Unit,
    ): List<ExecutableNormalizedField> {
        var executableChildren: ArrayList<ExecutableNormalizedField>? = null
        for (fields in children.values) {
            for (field in fields) {
                val executableChild = field.makeLegacyExecutable(variables, onMaterialized) ?: continue
                (executableChildren ?: ArrayList<ExecutableNormalizedField>().also { list -> executableChildren = list })
                    .add(executableChild)
            }
        }

        return executableChildren ?: listOf(
            makeTypeNameField(
                schema = schema,
                objectTypeNames = children.values.first().first().objectTypeNames,
                alias = placeholderTypenameField,
                level = level + 1,
            ).makeLegacyExecutable(emptyMap(), onMaterialized)!!,
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true

        return other is NadelField
            && hash == other.hash
            && objectTypeNames == other.objectTypeNames
            && signatureEquals(other)
            && children == other.children
    }

    override fun hashCode(): Int {
        return hash
    }

    internal fun mergeEquals(other: NadelField): Boolean {
        if (this === other) return true

        return mergeHashCode == other.mergeHashCode
            && signatureEquals(other)
            && children.size == other.children.size
            && mergeChildrenEquals(other)
    }

    private fun mergeChildrenEquals(other: NadelField): Boolean {
        return children.all { (resultKey, fields) ->
            val otherFields = other.children[resultKey] ?: return false
            when {
                fields === otherFields -> true
                fields.size != otherFields.size -> false
                fields.size == 1 -> fields.single().mergeChildEquals(otherFields.single())
                else -> fields.fastAll { field ->
                    otherFields.fastAny { candidate ->
                        field.mergeChildEquals(candidate)
                    }
                }
            }
        }
    }

    private fun mergeChildEquals(other: NadelField): Boolean {
        return if (narrowedObjectTypeNames || other.narrowedObjectTypeNames) {
            this == other
        } else {
            mergeEquals(other)
        }
    }

    private fun signatureEquals(other: NadelField): Boolean {
        return level == other.level
            && narrowedObjectTypeNames == other.narrowedObjectTypeNames
            && fieldName == other.fieldName
            && alias == other.alias
            && arguments == other.arguments
            && include == other.include
            && deferredExecutions == other.deferredExecutions
            && deferredExecutionConditions == other.deferredExecutionConditions
    }

    private fun calculateMergeHashCode(): Int {
        var result = fieldName.hashCode()
        result = 31 * result + alias.hashCode()
        result = 31 * result + arguments.hashCode()
        result = 31 * result + include.hashCode()
        result = 31 * result + deferredExecutions.hashCode()
        result = 31 * result + deferredExecutionConditions.hashCode()
        result = 31 * result + level
        result = 31 * result + narrowedObjectTypeNames.hashCode()

        var childrenHash = 0
        for ((resultKey, fields) in children) {
            var fieldsHash = 0
            fields.fastForEach { field ->
                fieldsHash += if (field.narrowedObjectTypeNames) field.hashCode() else field.mergeHashCode
            }
            childrenHash += resultKey.hashCode() xor fieldsHash
        }

        return 31 * result + childrenHash
    }

    companion object {
        const val placeholderTypenameField = "__nadel_placeholder"

        fun makeTypeNameField(
            schema: GraphQLSchema,
            objectTypeNames: Set<String>,
            alias: String?,
            level: Int,
        ): NadelField {
            return NadelField(
                schema = schema,
                variableDefinitions = emptyMap(),
                objectTypeNames = objectTypeNames,
                narrowedObjectTypeNames = false,
                fieldName = TypeNameMetaFieldDef.name,
                alias = alias,
                arguments = emptyMap(),
                children = emptyMap(),
                include = NadelIncludeDependsOn.True,
                deferredExecutions = emptySet(),
                level = level,
                deferredExecutionConditions = emptyMap(),
            )
        }
    }
}
