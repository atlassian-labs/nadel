package graphql.nadel.engine.util

import graphql.ErrorType
import graphql.ExecutionInput
import graphql.ExecutionResult
import graphql.ExecutionResultImpl.newExecutionResult
import graphql.GraphQLError
import graphql.GraphqlErrorBuilder.newError
import graphql.GraphqlErrorException
import graphql.execution.ExecutionId
import graphql.execution.ExecutionIdProvider
import graphql.execution.instrumentation.InstrumentationContext
import graphql.execution.instrumentation.InstrumentationState
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.incremental.DelayedIncrementalPartialResultImpl
import graphql.incremental.IncrementalPayload
import graphql.introspection.Introspection.SchemaMetaFieldDef
import graphql.introspection.Introspection.TypeMetaFieldDef
import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.ArrayValue
import graphql.language.BooleanValue
import graphql.language.Definition
import graphql.language.Document
import graphql.language.Field
import graphql.language.EnumTypeExtensionDefinition
import graphql.language.FloatValue
import graphql.language.ImplementingTypeDefinition
import graphql.language.InputObjectTypeExtensionDefinition
import graphql.language.IntValue
import graphql.language.InterfaceTypeExtensionDefinition
import graphql.language.ListType
import graphql.language.NonNullType
import graphql.language.NamedNode
import graphql.language.Node
import graphql.language.NullValue
import graphql.language.ObjectField
import graphql.language.ObjectTypeExtensionDefinition
import graphql.language.ObjectValue
import graphql.language.OperationDefinition
import graphql.language.OperationDefinition.Operation
import graphql.language.SDLDefinition
import graphql.language.SDLNamedDefinition
import graphql.language.ScalarTypeExtensionDefinition
import graphql.language.SchemaExtensionDefinition
import graphql.language.StringValue
import graphql.language.Type
import graphql.language.TypeName
import graphql.language.UnionTypeExtensionDefinition
import graphql.language.Value
import graphql.nadel.NadelOperationKind
import graphql.nadel.NadelServiceExecutionResultImpl
import graphql.nadel.ServiceExecutionResult
import graphql.nadel.engine.transform.query.NadelQueryPath
import graphql.nadel.instrumentation.NadelInstrumentation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationExecuteOperationParameters
import graphql.nadel.engine.compiler.NadelExecutableNormalizedOperationToAstCompiler
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.ExecutableNormalizedOperation
import graphql.normalized.ExecutableNormalizedOperationToAstCompiler.CompilerResult
import graphql.normalized.NormalizedInputValue
import graphql.normalized.VariablePredicate
import graphql.parser.Parser
import graphql.schema.FieldCoordinates
import graphql.schema.GraphQLCodeRegistry
import graphql.schema.GraphQLFieldDefinition
import graphql.schema.GraphQLFieldsContainer
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNamedType
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLSchema
import graphql.schema.GraphQLType
import graphql.schema.GraphQLTypeUtil
import graphql.schema.GraphQLUnmodifiedType
import graphql.schema.idl.TypeUtil
import kotlinx.coroutines.future.asDeferred
import org.intellij.lang.annotations.Language
import java.lang.invoke.MethodHandles

internal typealias AnyAstValue = Value<*>
internal typealias AnyAstNode = Node<*>
internal typealias AnyAstDefinition = Definition<*>
internal typealias AnyImplementingTypeDefinition = ImplementingTypeDefinition<*>
internal typealias AnyNamedNode = NamedNode<*>
internal typealias AnySDLNamedDefinition = SDLNamedDefinition<*>
internal typealias AnySDLDefinition = SDLDefinition<*>
internal typealias AnyAstType = Type<*>

fun newGraphQLError(
    message: String,
    errorType: ErrorType,
    extensions: MutableJsonMap = mutableMapOf(),
): GraphQLError {
    return newError()
        .message(message)
        .errorType(errorType)
        .extensions(extensions)
        .build()
}

/**
 * Maps a [raw] [JsonMap] to a [GraphQLError] with optional overrides in the parameters.
 */
fun toGraphQLError(
    raw: JsonMap,
    message: String? = raw["message"] as String?,
    extensions: JsonMap? = raw["extensions"] as JsonMap?,
    path: AnyList? = raw["path"] as AnyList?,
): GraphQLError {
    val errorBuilder = newError()
        .message(message ?: "An error has occurred")
    if (extensions != null) {
        errorBuilder.extensions(extensions)
    }
    if (path != null) {
        errorBuilder.path(path)
    }
    return errorBuilder.build()
}

fun GraphQLSchema.getField(coordinates: FieldCoordinates): GraphQLFieldDefinition? {
    return getType(coordinates.typeName)
        ?.let { it as? GraphQLFieldsContainer }
        ?.getField(coordinates.fieldName)
}

fun GraphQLSchema.getField(
    parent: GraphQLFieldsContainer,
    fieldName: String,
): GraphQLFieldDefinition? {
    return if (parent == queryType) {
        when (fieldName) {
            SchemaMetaFieldDef.name -> SchemaMetaFieldDef
            TypeMetaFieldDef.name -> TypeMetaFieldDef
            TypeNameMetaFieldDef.name -> TypeNameMetaFieldDef
            else -> parent.getField(fieldName)
        }
    } else {
        when (fieldName) {
            TypeNameMetaFieldDef.name -> TypeNameMetaFieldDef
            else -> parent.getField(fieldName)
        }
    }
}

fun GraphQLSchema.getOperationType(kind: NadelOperationKind): GraphQLObjectType? {
    return when (kind) {
        NadelOperationKind.Query -> queryType
        NadelOperationKind.Mutation -> mutationType
        NadelOperationKind.Subscription -> subscriptionType
    }
}

/**
 * Can find a field from a given field container via a field path syntax
 */
fun GraphQLFieldsContainer.getFieldAt(
    pathToField: List<String>,
): GraphQLFieldDefinition? {
    return getFieldAt(pathToField, pathIndex = 0)
}

fun GraphQLFieldsContainer.getFieldCoordinatesFor(
    pathToField: List<String>,
): FieldCoordinates? {
    val type = pathToField
        .subList(0, pathToField.lastIndex) // Drop last item quickly
        .fold(this) { container, fieldName ->
            val field = container.getField(fieldName) ?: return null
            field.type.unwrapAll() as? GraphQLFieldsContainer ?: return null
        }

    val fieldName = pathToField.last()

    return makeFieldCoordinates(type.name, fieldName)
}

fun GraphQLFieldsContainer.getFieldsAlong(
    pathToField: List<String>,
): List<GraphQLFieldDefinition> {
    var parent = this
    return pathToField.mapIndexed { index, fieldName ->
        val field = parent.getField(fieldName)
        if (index != pathToField.lastIndex) {
            parent = field.type.unwrapAll() as GraphQLFieldsContainer
        }
        field
    }
}

private fun GraphQLFieldsContainer.getFieldAt(
    pathToField: List<String>,
    pathIndex: Int,
): GraphQLFieldDefinition? {
    val field = getField(pathToField[pathIndex]) ?: return null
    return if (pathIndex == pathToField.lastIndex) {
        field
    } else {
        val possibleFieldContainer = field.type.unwrapAll()
        if (possibleFieldContainer is GraphQLFieldsContainer) {
            possibleFieldContainer.getFieldAt(pathToField, pathIndex + 1)
        } else {
            null
        }
    }
}

/**
 * Can find field containers via a field path syntax
 */
fun GraphQLFieldsContainer.getFieldContainerFor(
    pathToField: List<String>,
): GraphQLFieldsContainer? {
    return getFieldContainerFor(pathToField, pathIndex = 0)
}

private fun GraphQLFieldsContainer.getFieldContainerFor(
    pathToField: List<String>,
    pathIndex: Int,
): GraphQLFieldsContainer? {
    val field = getField(pathToField[pathIndex]) ?: return null
    return if (pathIndex == pathToField.lastIndex) {
        this
    } else {
        val possibleFieldContainer = field.type.unwrapAll()
        if (possibleFieldContainer is GraphQLFieldsContainer) {
            possibleFieldContainer.getFieldContainerFor(pathToField, pathIndex + 1)
        } else {
            null
        }
    }
}

private val ExecutableNormalizedFieldConstructor = ExecutableNormalizedField.Builder::class.java
    .getDeclaredConstructor(ExecutableNormalizedField::class.java)
    .also {
        it.trySetAccessible()
    }
    .let {
        MethodHandles.lookup().unreflectConstructor(it)
    }

fun ExecutableNormalizedField.toBuilder(): ExecutableNormalizedField.Builder {
    return ExecutableNormalizedFieldConstructor.invokeExact(this) as ExecutableNormalizedField.Builder
}

fun GraphQLCodeRegistry.toBuilder(): GraphQLCodeRegistry.Builder {
    var builder: GraphQLCodeRegistry.Builder? = null
    transform { builder = it }
    return builder!!
}

fun GraphQLSchema.toBuilder(): GraphQLSchema.Builder {
    return GraphQLSchema.newSchema(this)
}

private val GraphQLSchemaBuilderWithoutTypesConstructor = GraphQLSchema.BuilderWithoutTypes::class.java
    .getDeclaredConstructor(GraphQLSchema::class.java)
    .also {
        it.trySetAccessible()
    }
    .let {
        MethodHandles.lookup().unreflectConstructor(it)
    }

fun GraphQLSchema.toBuilderWithoutTypes(): GraphQLSchema.BuilderWithoutTypes {
    return GraphQLSchemaBuilderWithoutTypesConstructor.invokeExact(this) as GraphQLSchema.BuilderWithoutTypes
}

fun ExecutableNormalizedField.copyWithChildren(children: List<ExecutableNormalizedField>): ExecutableNormalizedField {
    fun fixParents(old: ExecutableNormalizedField?, new: ExecutableNormalizedField?) {
        if (old == null || new == null || new.parent == null) {
            return
        }
        val newParent = new.parent.toBuilder()
            .children(old.parent.children.filter { it !== old } + new)
            .build()
        new.replaceParent(newParent)
        // Do recursively for all ancestors
        fixParents(old = old.parent, new = newParent)
    }

    children.forEach {
        it.replaceParent(this)
    }

    return toBuilder()
        .children(children)
        .build()
        .also {
            fixParents(old = this, new = it)
        }
}

val ExecutableNormalizedField.queryPath: NadelQueryPath
    get() = NadelQueryPath(
        getPath(ExecutableNormalizedField::getResultKey)
    )

val ExecutableNormalizedField.fieldPath: NadelQueryPath
    get() = NadelQueryPath(
        getPath(ExecutableNormalizedField::getFieldName)
    )

private inline fun ExecutableNormalizedField.getPath(
    pathSegmentExtractor: (ExecutableNormalizedField) -> String,
): List<String> {
    var count = 0

    run {
        var cursor: ExecutableNormalizedField = this
        while (true) {
            count++
            cursor = cursor.parent ?: break
        }
    }

    val array = arrayOfNulls<String>(count)
    run {
        var cursor: ExecutableNormalizedField = this
        var index = count - 1
        while (true) {
            array[index] = pathSegmentExtractor(cursor)
            index--
            cursor = cursor.parent ?: break
        }
    }

    @Suppress("UNCHECKED_CAST")
    return array.asList() as List<String>
}

inline fun <reified T : AnyAstDefinition> Document.getDefinitionsOfType(): List<T> {
    return getDefinitionsOfType(T::class.java)
}

fun deepClone(
    fields: List<ExecutableNormalizedField>,
): List<ExecutableNormalizedField> {
    return fields.map { field ->
        field.toBuilder()
            .children(deepClone(fields = field.children))
            .build()
            .also { newField ->
                newField.children
                    .forEach { child ->
                        child.replaceParent(newField)
                    }
            }
    }
}

internal fun structurallyEquals(first: GraphQLType, second: GraphQLType): Boolean {
    if (first === second) {
        return true
    }

    return first.whenType(
        listType = {
            second is GraphQLList && structurallyEquals(it.wrappedType, second.wrappedType)
        },
        nonNull = {
            second is GraphQLNonNull && structurallyEquals(it.wrappedType, second.wrappedType)
        },
        unmodifiedType = {
            second is GraphQLUnmodifiedType && it.name == second.name
        },
    )
}

internal fun structuralHashCode(type: GraphQLType): Int {
    return type.whenType(
        listType = {
            31 * structuralHashCode(it.wrappedType) + '['.code
        },
        nonNull = {
            31 * structuralHashCode(it.wrappedType) + '!'.code
        },
        unmodifiedType = {
            it.name.hashCode()
        },
    )
}

fun GraphQLType.unwrapOne(): GraphQLType {
    return GraphQLTypeUtil.unwrapOne(this)
}

fun GraphQLType.unwrapAll(): GraphQLUnmodifiedType {
    return GraphQLTypeUtil.unwrapAll(this)
}

fun GraphQLType.unwrapNonNull(): GraphQLType {
    return GraphQLTypeUtil.unwrapNonNull(this)
}

val GraphQLType.isList: Boolean get() = GraphQLTypeUtil.isList(this)
val GraphQLType.isNonNull: Boolean get() = GraphQLTypeUtil.isNonNull(this)
val GraphQLType.isNullable: Boolean get() = !isNonNull
val GraphQLType.isWrapped: Boolean get() = GraphQLTypeUtil.isWrapped(this)
val GraphQLType.isNotWrapped: Boolean get() = GraphQLTypeUtil.isNotWrapped(this)

fun AnyAstType.unwrapOne(): AnyAstType {
    return TypeUtil.unwrapOne(this)
}

fun AnyAstType.unwrapAll(): TypeName {
    return TypeUtil.unwrapAll(this)
}

fun AnyAstType.unwrapNonNull(): AnyAstType {
    return if (isNonNull) unwrapOne() else this
}

val AnyAstType.isList: Boolean get() = TypeUtil.isList(this)
val AnyAstType.isNonNull: Boolean get() = TypeUtil.isNonNull(this)
val AnyAstType.isWrapped: Boolean get() = TypeUtil.isWrapped(this)
val AnyAstType.isNotWrapped: Boolean get() = !isWrapped

fun makeFieldCoordinates(typeName: String, fieldName: String): FieldCoordinates {
    return FieldCoordinates.coordinates(typeName, fieldName)
}

fun makeFieldCoordinates(parentType: GraphQLFieldsContainer, field: GraphQLFieldDefinition): FieldCoordinates {
    return makeFieldCoordinates(typeName = parentType.name, fieldName = field.name)
}

fun ExecutionIdProvider.provide(executionInput: ExecutionInput): ExecutionId {
    return provide(executionInput.query, executionInput.operationName, executionInput.context)
}

fun newServiceExecutionResult(
    data: MutableJsonMap = mutableMapOf(),
    errors: MutableList<MutableJsonMap?> = mutableListOf(),
    extensions: MutableJsonMap = mutableMapOf(),
): ServiceExecutionResult {
    return NadelServiceExecutionResultImpl(data, errors, extensions)
}

fun newExecutionResult(
    data: Any? = null,
    error: GraphQLError,
): ExecutionResult {
    return newExecutionResult()
        .data(data)
        .addError(error)
        .build()
}

fun newExecutionErrorResult(
    field: ExecutableNormalizedField,
    error: GraphQLError,
): ExecutionResult {
    return newExecutionResult(
        data = mutableMapOf(
            field.resultKey to null,
        ),
        error = error,
    )
}

fun newServiceExecutionErrorResult(
    field: ExecutableNormalizedField,
    error: GraphQLError,
): ServiceExecutionResult {
    return newServiceExecutionErrorResult(fields = listOf(field), error = error)
}

fun newServiceExecutionErrorResult(
    fields: List<ExecutableNormalizedField>,
    error: GraphQLError,
): ServiceExecutionResult {
    val data: MutableMap<String, Any?> = mutableMapOf()
    for (field in fields) {
        data[field.resultKey] = null
    }
    return NadelServiceExecutionResultImpl(
        data = data,
        errors = mutableListOf(
            error.toSpecification(),
        ),
    )
}

fun ExecutableNormalizedField.getOperationKind(
    schema: GraphQLSchema,
): Operation {
    val objectTypeName = objectTypeNames.singleOrNull()
        ?: error("Top level field can only belong to one operation type")
    return when {
        schema.queryType.name == objectTypeName -> Operation.QUERY
        schema.mutationType?.name?.equals(objectTypeName) == true -> Operation.MUTATION
        schema.subscriptionType?.name?.equals(objectTypeName) == true -> Operation.SUBSCRIPTION
        else -> error("Type '$objectTypeName' is not one of the standard GraphQL operation types")
    }
}

fun Operation.getType(schema: GraphQLSchema): GraphQLObjectType {
    return when (this) {
        Operation.QUERY -> schema.queryType
        Operation.MUTATION -> schema.mutationType
        Operation.SUBSCRIPTION -> schema.subscriptionType
    }
}

/**
 * Standard [Document.getOperationDefinition] does not suit needs as it doesn't handle null
 * operation names, and returns a yucky [java.util.Optional].
 *
 * Don't use [graphql.language.NodeUtil.getOperation] because that does weird things and stores
 * operation and fragment definitions in [Map]s.
 */
internal fun Document.getOperationDefinitionOrNull(operationName: String?): OperationDefinition? {
    if (operationName.isNullOrEmpty()) {
        return definitions.singleOfTypeOrNull()
    }

    return definitions.singleOfTypeOrNull<OperationDefinition> { def ->
        def.name == operationName
    }
}

internal suspend fun NadelInstrumentation.beginExecute(
    query: ExecutableNormalizedOperation,
    queryDocument: Document,
    operationDefinition: OperationDefinition,
    executionInput: ExecutionInput,
    graphQLSchema: GraphQLSchema,
    instrumentationState: InstrumentationState?,
): InstrumentationContext<ExecutionResult>? {
    val nadelInstrumentationExecuteOperationParameters = NadelInstrumentationExecuteOperationParameters(
        query,
        queryDocument,
        graphQLSchema,
        executionInput.variables,
        operationDefinition,
        instrumentationState,
        executionInput.context,
    )

    return beginExecute(nadelInstrumentationExecuteOperationParameters)
        .asDeferred()
        .await()
}

/**
 * Turns GraphQL types to object types when possible e.g. finds concrete implementations
 * for interfaces, gets object types inside unions, and returns objects as is.
 */
inline fun resolveObjectTypes(
    schema: GraphQLSchema,
    type: GraphQLType,
    onNotObjectType: (GraphQLType) -> Nothing,
): List<GraphQLObjectType> {
    return type.unwrapAll()
        .whenType(
            enumType = onNotObjectType,
            inputObjectType = onNotObjectType,
            interfaceType = { interfaceType ->
                schema.getImplementations(interfaceType)
                    .map { objectImpl -> objectImpl }
            },
            objectType = {
                listOf(it)
            },
            scalarType = onNotObjectType,
            unionType = { unionType ->
                unionType.types
                    .map { memberType ->
                        memberType as? GraphQLObjectType
                            ?: throw IllegalArgumentException("Member type must be object but found ${memberType?.javaClass?.name}")
                    }
            },
        )
}

/**
 * Creates a GraphQLErrorException based on the data of this GraphQLError
 */
fun GraphQLError.toGraphQLErrorException(): GraphqlErrorException {
    return GraphqlErrorException.newErrorException()
        .message(this.message)
        .sourceLocations(this.locations)
        .errorClassification(this.errorType)
        .path(this.path)
        .extensions(this.extensions)
        .build()
}

val AnyAstNode.isExtensionDef: Boolean
    get() {
        return this is ObjectTypeExtensionDefinition
            || this is InterfaceTypeExtensionDefinition
            || this is EnumTypeExtensionDefinition
            || this is ScalarTypeExtensionDefinition
            || this is InputObjectTypeExtensionDefinition
            || this is SchemaExtensionDefinition
            || this is UnionTypeExtensionDefinition
    }

fun makeNormalizedInputValue(
    type: GraphQLInputType,
    value: AnyAstValue,
): NormalizedInputValue {
    return NormalizedInputValue(
        GraphQLTypeUtil.simplePrint(type), // type name
        value, // value
    )
}

/**
 * Will return a new NormalizedInputValue with a new typename. The type will be renamed but the
 * original wrapping will be intact.
 *
 * todo: find a better way of doing this? currently it's just a string.replace hack
 */
fun NormalizedInputValue.withNewUnwrappedTypeName(newTypeName: String): NormalizedInputValue {
    val newTypenameWithOriginalWrapping = this.typeName.replace(this.unwrappedTypeName, newTypeName)
    return NormalizedInputValue(newTypenameWithOriginalWrapping, this.value)
}

internal fun javaValueToAstValue(value: Any?): AnyAstValue {
    return when (value) {
        is AnyList -> ArrayValue(
            value.map(::javaValueToAstValue),
        )

        is AnyMap -> ObjectValue
            .newObjectValue()
            .objectFields(
                value.asJsonMap().map {
                    ObjectField(it.key, javaValueToAstValue(it.value))
                },
            )
            .build()

        null -> NullValue
            .newNullValue()
            .build()

        is Double -> FloatValue.newFloatValue()
            .value(value.toBigDecimal())
            .build()

        is Float -> FloatValue.newFloatValue()
            .value(value.toBigDecimal())
            .build()

        is Number -> IntValue.newIntValue()
            .value(value.toLong().toBigInteger())
            .build()

        is String -> StringValue.newStringValue()
            .value(value)
            .build()

        is Boolean -> BooleanValue.newBooleanValue()
            .value(value)
            .build()

        else -> error("Unknown value type '${value.javaClass.name}'")
    }
}

val GraphQLSchema.operationTypes
    get() = listOfNotNull(queryType, mutationType, subscriptionType)

fun compileToDocument(
    schema: GraphQLSchema,
    operationKind: Operation,
    operationName: String?,
    topLevelFields: List<ExecutableNormalizedField>,
    variablePredicate: VariablePredicate?,
    deferSupport: Boolean = false,
    forcePrintBareFields: Set<ExecutableNormalizedField> = emptySet(),
): CompilerResult {
    if (deferSupport) {
        return NadelExecutableNormalizedOperationToAstCompiler.compileToDocumentWithDeferSupport(
            schema,
            operationKind,
            operationName,
            topLevelFields,
            variablePredicate,
            forcePrintBareFields,
        )
    } else {
        return NadelExecutableNormalizedOperationToAstCompiler.compileToDocument(
            schema,
            operationKind,
            operationName,
            topLevelFields,
            variablePredicate,
            forcePrintBareFields,
        )
    }
}

fun DelayedIncrementalPartialResult.copy(
    incremental: List<IncrementalPayload>? = this.incremental,
    extensions: Map<Any?, Any?>? = this.extensions,
    hasNext: Boolean = this.hasNext(),
): DelayedIncrementalPartialResult {
    return DelayedIncrementalPartialResultImpl.newIncrementalExecutionResult()
        .hasNext(hasNext)
        .incrementalItems(incremental)
        .extensions(extensions)
        .build()
}

internal fun ExecutableNormalizedField.getFieldDefinitionSequence(
    schema: GraphQLSchema,
): Sequence<GraphQLFieldDefinition> {
    return objectTypeNames
        .asSequence()
        .map { parentTypeName ->
            schema.getTypeAs<GraphQLObjectType>(parentTypeName).getField(name)
        }
}

internal inline fun <reified T : SDLDefinition<*>> parseDefinition(
    @Language("GraphQL")
    sdl: String,
): T {
    return Parser.parse(sdl).definitions.singleOfType()
}

fun GraphQLSchema.isOperationType(type: GraphQLNamedType): Boolean {
    return type === queryType || type === mutationType || type === subscriptionType
}

val OperationDefinition.operationKind: NadelOperationKind
    get() {
        return when (operation) {
            Operation.QUERY -> NadelOperationKind.Query
            Operation.MUTATION -> NadelOperationKind.Mutation
            Operation.SUBSCRIPTION -> NadelOperationKind.Subscription
        }
    }

fun Field.hasSelections(): Boolean {
    return selectionSet?.selections.orEmpty().isNotEmpty()
}

fun GraphQLSchema.getField(parentName: String, fieldName: String): GraphQLFieldDefinition? {
    return getField(typeMap[parentName] as GraphQLFieldsContainer, fieldName)
}

fun GraphQLUnmodifiedType.toObjectTypes(schema: GraphQLSchema): Sequence<GraphQLObjectType> {
    return whenType(
        enumType = {
            emptySequence()
        },
        inputObjectType = {
            emptySequence()
        },
        interfaceType = {
            schema.getImplementations(it).asSequence()
        },
        objectType = {
            sequenceOf(it)
        },
        scalarType = {
            emptySequence()
        },
        unionType = {
            @Suppress("UNCHECKED_CAST") // Must be resolved by now
            (it.types as List<GraphQLObjectType>).asSequence()
        },
    )
}

fun GraphQLType.toAst(): Type<*> {
    return whenType(
        listType = {
            ListType(it.wrappedType.toAst())
        },
        nonNull = {
            NonNullType(it.wrappedType.toAst())
        },
        unmodifiedType = {
            TypeName(it.name)
        },
    )
}
