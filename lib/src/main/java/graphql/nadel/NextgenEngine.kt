package graphql.nadel

import graphql.ErrorType
import graphql.ExecutionInput
import graphql.ExecutionResult
import graphql.GraphQLError
import graphql.execution.ExecutionIdProvider
import graphql.execution.UnknownOperationException
import graphql.execution.instrumentation.InstrumentationState
import graphql.incremental.DeferPayload
import graphql.incremental.IncrementalExecutionResultImpl
import graphql.introspection.Introspection.TypeNameMetaFieldDef
import graphql.language.Document
import graphql.language.OperationDefinition
import graphql.nadel.engine.NadelExecutionContext
import graphql.nadel.engine.NadelIncrementalResultSupport
import graphql.nadel.engine.NadelServiceExecutionContext
import graphql.nadel.engine.blueprint.IntrospectionService
import graphql.nadel.engine.blueprint.NadelIntrospectionRunnerFactory
import graphql.nadel.engine.instrumentation.NadelInstrumentationTimer
import graphql.nadel.engine.plan.NadelExecutionPlan
import graphql.nadel.engine.plan.NadelExecutionPlanFactory
import graphql.nadel.engine.transform.NadelTransform
import graphql.nadel.engine.transform.query.DynamicServiceResolution
import graphql.nadel.engine.transform.query.NadelFieldToService
import graphql.nadel.engine.transform.query.NadelQueryTransformer
import graphql.nadel.engine.transform.result.NadelResultTransformer
import graphql.nadel.engine.transform.skipInclude.NadelSkipIncludeTransform.Companion.isSkipIncludeArtificialField
import graphql.nadel.engine.util.MutableJsonMap
import graphql.nadel.engine.util.beginExecute
import graphql.nadel.engine.util.compileToDocument
import graphql.nadel.engine.util.getOperationDefinitionOrNull
import graphql.nadel.engine.util.getOperationKind
import graphql.nadel.engine.util.newExecutionResult
import graphql.nadel.engine.util.newGraphQLError
import graphql.nadel.engine.util.newServiceExecutionErrorResult
import graphql.nadel.engine.util.newServiceExecutionResult
import graphql.nadel.engine.util.provide
import graphql.nadel.engine.util.singleOfType
import graphql.nadel.engine.util.strictAssociateBy
import graphql.nadel.engine.util.toGraphQLError
import graphql.nadel.hooks.NadelExecutionHooks
import graphql.nadel.hooks.createServiceExecutionContext
import graphql.nadel.instrumentation.NadelInstrumentation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationIsTimingEnabledParameters
import graphql.nadel.instrumentation.parameters.NadelInstrumentationOnExceptionParameters
import graphql.nadel.instrumentation.parameters.NadelInstrumentationOnGraphQLErrorsParameters
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.ChildStep.Companion.DocumentCompilation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.ChildStep.Companion.OperationCompilation
import graphql.nadel.instrumentation.parameters.NadelInstrumentationTimingParameters.RootStep
import graphql.nadel.instrumentation.parameters.child
import graphql.nadel.query.NadelOperation
import graphql.nadel.query.NadelOperationCache
import graphql.nadel.query.NadelOperationCacheKey
import graphql.nadel.query.NadelOperationFactory
import graphql.nadel.query.NadelOperationFactoryCache
import graphql.nadel.result.NadelResultMerger
import graphql.nadel.result.NadelResultTracker
import graphql.nadel.time.NadelInternalLatencyTracker
import graphql.nadel.util.NamespacedUtil.isNamespacedFieldLike
import graphql.nadel.util.OperationNameUtil
import graphql.nadel.validation.NadelSchemaValidation
import graphql.normalized.ExecutableNormalizedField
import graphql.normalized.ExecutableNormalizedOperationFactory.createExecutableNormalizedOperationWithRawVariables
import graphql.normalized.ExecutableNormalizedOperationToAstCompiler.CompilerResult
import graphql.schema.GraphQLSchema
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.future.asCompletableFuture
import kotlinx.coroutines.future.asDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.reactive.asFlow
import kotlinx.coroutines.reactive.asPublisher
import kotlinx.coroutines.supervisorScope
import java.util.concurrent.CompletableFuture
import kotlin.time.Duration.Companion.milliseconds
import graphql.nadel.query.compileToDocument as compileToDocumentWithNewFactory
import graphql.normalized.ExecutableNormalizedOperationFactory.Options.defaultOptions as executableNormalizedOperationFactoryOptions

internal class NextgenEngine(
    private val engineSchema: GraphQLSchema,
    private val querySchema: GraphQLSchema,
    private val instrumentation: NadelInstrumentation,
    private val executionHooks: NadelExecutionHooks,
    private val executionIdProvider: ExecutionIdProvider,
    private val maxQueryDepth: Int,
    private val maxFieldCount: Int,
    operationFactoryCacheFactory: NadelOperationFactoryCache.Factory?,
    operationCacheFactory: (() -> NadelOperationCache)?,
    services: List<Service>,
    transforms: List<NadelTransform<out Any>>,
    introspectionRunnerFactory: NadelIntrospectionRunnerFactory,
    nadelValidation: NadelSchemaValidation,
) {
    private val engineSchemaOperationFactoryCache = operationFactoryCacheFactory?.let(::NadelOperationFactoryCache)
    private val querySchemaOperationFactoryCache = operationFactoryCacheFactory?.let(::NadelOperationFactoryCache)
    private val engineSchemaOperationCache = operationCacheFactory?.invoke()
    private val querySchemaOperationCache = operationCacheFactory?.invoke()
    private val coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val services: Map<String, Service> = services.strictAssociateBy { it.name }
    private val engineSchemaIntrospectionService = IntrospectionService(engineSchema, introspectionRunnerFactory)
    private val overallExecutionBlueprint = nadelValidation
        .validateAndGenerateBlueprint(NadelSchemas(engineSchema, services))
    private val executionPlanner = NadelExecutionPlanFactory.create(
        executionBlueprint = overallExecutionBlueprint,
        engine = this,
        transforms = transforms,
        executionHooks = executionHooks,
    )
    private val resultTransformer = NadelResultTransformer(overallExecutionBlueprint)
    private val dynamicServiceResolution = DynamicServiceResolution(
        engineSchema = engineSchema,
        executionHooks = executionHooks,
        services = services,
    )
    private val fieldToService = NadelFieldToService(
        querySchema = querySchema,
        overallExecutionBlueprint = overallExecutionBlueprint,
        introspectionRunnerFactory = introspectionRunnerFactory,
        dynamicServiceResolution = dynamicServiceResolution,
    )
    private val baseParseOptions = executableNormalizedOperationFactoryOptions()
        .maxChildrenDepth(maxQueryDepth)
        .maxFieldsCount(maxFieldCount)

    fun execute(
        executionInput: ExecutionInput,
        queryDocument: Document,
        instrumentationState: InstrumentationState?,
        nadelExecutionParams: NadelExecutionParams,
    ): CompletableFuture<ExecutionResult> {
        return coroutineScope.async {
            executeCoroutine(
                executionInput,
                queryDocument,
                instrumentationState,
                nadelExecutionParams.executionHints,
                nadelExecutionParams.latencyTracker,
            )
        }.asCompletableFuture()
    }

    fun close() {
        // Closes the scope after letting in flight requests go through
        coroutineScope.launch {
            delay(60_000.milliseconds) // Wait a minute
            coroutineScope.cancel()
        }
    }

    private suspend fun executeCoroutine(
        executionInput: ExecutionInput,
        queryDocument: Document,
        instrumentationState: InstrumentationState?,
        executionHints: NadelExecutionHints,
        latencyTracker: NadelInternalLatencyTracker,
    ): ExecutionResult = supervisorScope {
        try {
            val operationDefinition = queryDocument.getOperationDefinitionOrNull(executionInput.operationName)
                ?: throw UnknownOperationException("Must provide operation name if query contains multiple operations")

            val timer = makeTimer(operationDefinition, executionInput, latencyTracker, instrumentationState)

            val executeOnEngineSchema = executionHints.executeOnEngineSchema()
            val schema = if (executeOnEngineSchema) {
                engineSchema
            } else {
                querySchema
            }
            val operation = if (executionHints.newQueryFactory()) {
                val operationName = executionInput.operationName
                val deferSupport = executionHints.deferSupport()
                val operationCache = if (executeOnEngineSchema) engineSchemaOperationCache else querySchemaOperationCache

                fun parseOperation(): NadelOperation {
                    return timer.time(step = RootStep.OperationParsing, isEnabled = true) {
                        NadelOperationFactory(
                            schema = schema,
                            document = queryDocument,
                            operationName = operationName,
                            maxFieldCount = maxFieldCount,
                            maxDepthCount = maxQueryDepth,
                            deferSupport = deferSupport,
                            cache = if (executeOnEngineSchema) engineSchemaOperationFactoryCache else querySchemaOperationFactoryCache,
                        ).create()
                    }
                }

                val normalizedOperation = if (operationCache == null) {
                    parseOperation()
                } else {
                    operationCache.getOperation(
                        key = NadelOperationCacheKey(
                            schema = schema,
                            query = executionInput.query,
                            operationName = operationName,
                            deferSupport = deferSupport,
                        ),
                        onCacheMiss = { parseOperation() },
                    )
                }
                timer.time(step = RootStep.OperationBuilding, isEnabled = true) {
                    normalizedOperation.makeLegacyExecutable(
                        variables = executionInput.variables,
                        graphQLContext = executionInput.graphQLContext,
                        locale = executionInput.locale,
                    )
                }
            } else {
                val operationParseOptions = baseParseOptions
                    .deferSupport(executionHints.deferSupport())

                timer.time(step = RootStep.ExecutableOperationParsing, isEnabled = true) {
                    createExecutableNormalizedOperationWithRawVariables(
                        schema,
                        queryDocument,
                        executionInput.operationName,
                        executionInput.rawVariables,
                        operationParseOptions
                            .graphQLContext(executionInput.graphQLContext),
                    )
                }
            }

            val incrementalResultSupport = NadelIncrementalResultSupport(operation)
            val resultTracker = NadelResultTracker()
            val executionContext = NadelExecutionContext(
                executionInput,
                operation,
                executionHooks,
                executionHints,
                instrumentationState,
                executionInput.executionId ?: executionIdProvider.provide(executionInput),
                timer,
                incrementalResultSupport,
                resultTracker,
                executionCoroutine = this
            )

            val beginExecuteContext = instrumentation.beginExecute(
                operation,
                queryDocument,
                operationDefinition,
                executionInput,
                engineSchema,
                instrumentationState,
            )

            val result: ExecutionResult = try {
                val fields = fieldToService.getServicesForTopLevelFields(executionContext)
                val results = coroutineScope {
                    fields
                        .map { (fields, service) ->
                            async {
                                try {
                                    val resolvedService = fieldToService.resolveDynamicService(fields, service)
                                    executeTopLevelField(
                                        topLevelFields = fields,
                                        service = resolvedService,
                                        executionContext = executionContext,
                                    )
                                } catch (e: Throwable) {
                                    when (e) {
                                        is GraphQLError -> {
                                            instrumentation.onException(
                                                NadelInstrumentationOnExceptionParameters(
                                                    exception = e,
                                                    instrumentationState = instrumentationState,
                                                    serviceName = service.name,
                                                ),
                                            )

                                            newServiceExecutionErrorResult(fields, error = e)
                                        }
                                        else -> throw e
                                    }
                                }
                            }
                        }
                }.awaitAll()

                NadelResultMerger.mergeResults(operation.topLevelFields, engineSchema, results)
            } catch (e: Throwable) {
                beginExecuteContext?.onCompleted(null, e)
                throw e
            }

            beginExecuteContext?.onCompleted(result, null)
            incrementalResultSupport.onInitialResultComplete()

            // todo: maybe pass in the incremental version that's built below into here
            resultTracker.complete(result)

            if (incrementalResultSupport.hasDeferredResults()) {
                IncrementalExecutionResultImpl.Builder()
                    .from(result)
                    .incrementalItemPublisher(incrementalResultSupport.resultFlow().asPublisher())
                    .build()
            } else {
                result
            }
        } catch (e: Throwable) {
            when (e) {
                is GraphQLError -> {
                    instrumentation.onException(
                        NadelInstrumentationOnExceptionParameters(
                            exception = e,
                            instrumentationState = instrumentationState,
                            serviceName = null,
                        ),
                    )

                    newExecutionResult(error = e)
                }
                else -> throw e
            }
        }
    }

    internal suspend fun executeHydration(
        topLevelField: ExecutableNormalizedField,
        service: Service,
        executionContext: NadelExecutionContext,
        hydrationDetails: ServiceExecutionHydrationDetails,
    ): ServiceExecutionResult {
        return try {
            executeTopLevelField(
                topLevelFields = listOf(topLevelField),
                service = service,
                executionContext = executionContext.copy(
                    hydrationDetails = hydrationDetails,
                ),
            )
        } catch (e: Exception) {
            when (e) {
                is GraphQLError -> newServiceExecutionErrorResult(
                    field = topLevelField,
                    error = e,
                )
                else -> throw e
            }
        }
    }

    internal suspend fun executePartitionedCall(
        topLevelField: ExecutableNormalizedField,
        service: Service,
        executionContext: NadelExecutionContext,
    ): ServiceExecutionResult {
        return executeTopLevelField(
            topLevelFields = listOf(topLevelField),
            service = service,
            executionContext = executionContext.copy(
                isPartitionedCall = true,
            ),
        )
    }

    private suspend fun executeTopLevelField(
        topLevelFields: List<ExecutableNormalizedField>,
        service: Service,
        executionContext: NadelExecutionContext,
    ): ServiceExecutionResult {
        val serviceExecutionContext = executionHooks.createServiceExecutionContext(service)

        val timer = executionContext.timer
        val executionPlan = timer.time(step = RootStep.ExecutionPlanning) {
            executionPlanner.create(
                executionContext = executionContext,
                serviceExecutionContext = serviceExecutionContext,
                services = services,
                service = service,
                rootFields = topLevelFields,
                serviceHydrationDetails = executionContext.hydrationDetails,
            )
        }
        val queryTransform = timer.time(step = RootStep.QueryTransforming) {
            transformQuery(
                service = service,
                executionContext = executionContext,
                serviceExecutionContext = serviceExecutionContext,
                executionPlan = executionPlan,
                fields = topLevelFields
            )
        }
        val result: ServiceExecutionResult = timer.time(step = RootStep.ServiceExecution.child(service.name)) {
            executeService(
                service = service,
                topLevelFields = queryTransform.result,
                executionContext = executionContext,
                serviceExecutionContext = serviceExecutionContext,
                executionHydrationDetails = executionContext.hydrationDetails,
                forcePrintBareFields = queryTransform.forcePrintBareFields,
            )
        }
        if (result is NadelIncrementalServiceExecutionResult) {
            executionContext.incrementalResultSupport.defer(
                result.incrementalItemPublisher
                    .asFlow()
                    .onEach { delayedIncrementalResult ->
                        // Transform
                        delayedIncrementalResult.incremental
                            ?.filterIsInstance<DeferPayload>()
                            ?.forEach { deferPayload ->
                                resultTransformer
                                    .transform(
                                        executionContext = executionContext,
                                        serviceExecutionContext = serviceExecutionContext,
                                        executionPlan = executionPlan,
                                        artificialFields = queryTransform.artificialFields,
                                        overallToUnderlyingFields = queryTransform.overallToUnderlyingFields,
                                        service = service,
                                        result = result,
                                        deferPayload = deferPayload,
                                    )
                            }
                    }
            )
        }
        // Introspection fields are never batched with other fields (see NadelFieldToService),
        // so an all-introspection batch needs no result transformation.
        if (!topLevelFields.all { it.name.startsWith("__") }) {
            timer.time(step = RootStep.ResultTransforming) {
                resultTransformer.transform(
                    executionContext = executionContext,
                    serviceExecutionContext = serviceExecutionContext,
                    executionPlan = executionPlan,
                    artificialFields = queryTransform.artificialFields,
                    overallToUnderlyingFields = queryTransform.overallToUnderlyingFields,
                    service = service,
                    result = result,
                )
            }
        }

        val errors = result.errors.mapNotNull { it?.let(::toGraphQLError) }
        if (errors.isNotEmpty()) {
            instrumentation.onGraphQLErrors(
                NadelInstrumentationOnGraphQLErrorsParameters(
                    errors = errors,
                    instrumentationState = executionContext.instrumentationState,
                    serviceName = service.name,
                ),
            )
        }

        return result
    }

    private suspend fun executeService(
        service: Service,
        topLevelFields: List<ExecutableNormalizedField>,
        executionContext: NadelExecutionContext,
        serviceExecutionContext: NadelServiceExecutionContext,
        executionHydrationDetails: ServiceExecutionHydrationDetails? = null,
        forcePrintBareFields: Set<ExecutableNormalizedField> = emptySet(),
    ): ServiceExecutionResult {
        val timer = executionContext.timer

        val executionInput = executionContext.executionInput


        val compileResult = if (executionContext.hints.newQueryFactory()) {
            timer.time(step = OperationCompilation, isEnabled = true) {
                val (document, variables) = compileToDocumentWithNewFactory(
                    schema = service.underlyingSchema,
                    operationName = getOperationName(service, executionContext),
                    fields = topLevelFields,
                    operationKind = topLevelFields.first().getOperationKind(engineSchema),
                    forcePrintBareFields = forcePrintBareFields,
                )
                CompilerResult(document, variables)
            }
        } else {
            timer.time(step = DocumentCompilation, isEnabled = true) {
                compileToDocument(
                    schema = service.underlyingSchema,
                    operationKind = topLevelFields.first().getOperationKind(engineSchema),
                    operationName = getOperationName(service, executionContext),
                    topLevelFields = topLevelFields,
                    variablePredicate = { _, _, _ -> true },
                    deferSupport = executionContext.hints.deferSupport(),
                    forcePrintBareFields = forcePrintBareFields,
                )
            }
        }

        val serviceExecParams = ServiceExecutionParameters(
            query = compileResult.document,
            context = executionInput.context,
            graphQLContext = executionInput.graphQLContext,
            executionId = executionInput.executionId ?: executionIdProvider.provide(executionInput),
            variables = compileResult.variables,
            operationDefinition = compileResult.document.definitions.singleOfType(),
            executionContext = executionContext,
            serviceExecutionContext = serviceExecutionContext,
            hydrationDetails = executionHydrationDetails,
            executableNormalizedFields = topLevelFields,
        )

        val serviceExecution = getServiceExecution(service, topLevelFields)
        val serviceExecResult = try {
            serviceExecution.execute(serviceExecParams)
                .asDeferred()
                .await()
        } catch (e: Exception) {
            val serviceName = service.name

            instrumentation.onException(
                NadelInstrumentationOnExceptionParameters(
                    exception = e,
                    instrumentationState = executionContext.instrumentationState,
                    serviceName = serviceName,
                ),
            )

            val error = if (e is GraphQLError) {
                e
            } else {
                val exceptionClass = e.javaClass.simpleName
                NadelUncaughtExecutionError(
                    message = "An $exceptionClass occurred invoking the service $serviceName",
                    extensions = emptyMap(),
                    cause = e,
                )
            }
            newServiceExecutionResult(errors = mutableListOf(error.toSpecification()))
        }

        return transformResult(serviceExecResult, topLevelFields, service, executionContext.hints)
    }

    private fun transformResult(
        serviceExecResult: ServiceExecutionResult,
        topLevelFields: List<ExecutableNormalizedField>,
        service: Service,
        hints: NadelExecutionHints,
    ): ServiceExecutionResult {
        //
        // the old code path was trying to only send back data elements for top level fields it knows about
        // as if a fault GraphQL service is somehow putting in rogue elements.  With deep renames this become
        // a problem when there was no data section.  So the new code is to just leave the result along and trust
        // that the downstream GraphQL service is following protocol and avoid this copying all together
        //
        // eventually once rolled out, the old code path can be deleted
        //
        if (hints.leaveServiceResultAloneHint.invoke(service)) {
            return serviceExecResult
        }
        val transformedData: MutableJsonMap = serviceExecResult.data
            .let { data ->
                // Ensures data always has non-deferred root fields as keys
                topLevelFields
                    .asSequence()
                    .filter { field ->
                        field.deferredExecutions.isEmpty() || field.resultKey in data
                    }
                    .map {
                        it.resultKey
                    }
                    .associateWithTo(mutableMapOf()) { resultKey ->
                        data[resultKey]
                    }
            }

        return when (serviceExecResult) {
            is NadelServiceExecutionResultImpl -> serviceExecResult.copy(data = transformedData)
            is NadelIncrementalServiceExecutionResult -> serviceExecResult.copy(data = transformedData)
        }
    }

    private fun getServiceExecution(
        service: Service,
        topLevelFields: List<ExecutableNormalizedField>,
    ): ServiceExecution {
        return if (isOnlyTopLevelFieldTypename(topLevelFields, service)) {
            engineSchemaIntrospectionService.serviceExecution
        } else {
            service.serviceExecution
        }
    }

    private fun isOnlyTopLevelFieldTypename(
        topLevelFields: List<ExecutableNormalizedField>,
        service: Service,
    ): Boolean {
        val topLevelField = topLevelFields.singleOrNull() ?: return false

        if (topLevelField.name == TypeNameMetaFieldDef.name) {
            return true
        }

        return isNamespacedFieldLike(service, topLevelField)
            && topLevelField.hasChildren()
            && topLevelField.children.all { it.name == TypeNameMetaFieldDef.name }
            && topLevelField.children.none(::isSkipIncludeArtificialField)
    }

    private fun getOperationName(service: Service, executionContext: NadelExecutionContext): String? {
        val originalOperationName = executionContext.query.operationName
        return if (executionContext.hints.legacyOperationNames(service)) {
            OperationNameUtil.getLegacyOperationName(service.name, originalOperationName)
        } else {
            originalOperationName
        }
    }

    private suspend fun transformQuery(
        service: Service,
        executionContext: NadelExecutionContext,
        serviceExecutionContext: NadelServiceExecutionContext,
        executionPlan: NadelExecutionPlan,
        fields: List<ExecutableNormalizedField>,
    ): NadelQueryTransformer.TransformResult {
        return NadelQueryTransformer.transformQuery(
            overallExecutionBlueprint,
            service,
            executionContext,
            serviceExecutionContext,
            executionPlan,
            fields,
        )
    }

    private fun makeTimer(
        operationDefinition: OperationDefinition,
        executionInput: ExecutionInput,
        latencyTracker: NadelInternalLatencyTracker,
        instrumentationState: InstrumentationState?,
    ): NadelInstrumentationTimer {
        val isTimerEnabled = instrumentation.isTimingEnabled(
            params = NadelInstrumentationIsTimingEnabledParameters(
                instrumentationState = instrumentationState,
                context = executionInput.context,
                operationName = operationDefinition.name,
            ),
        )

        return NadelInstrumentationTimer(
            isEnabled = isTimerEnabled,
            ticker = latencyTracker::getInternalLatency,
            instrumentation = instrumentation,
            userContext = executionInput.context,
            instrumentationState = instrumentationState,
        )
    }
}
