package graphql.nadel

import graphql.nadel.hints.NadelLeaveServiceResultAloneHint
import graphql.nadel.hints.LegacyOperationNamesHint
import graphql.nadel.hints.NadelBatchNamespacedRootFieldsHint
import graphql.nadel.hints.NadelBatchRootFieldsHint
import graphql.nadel.hints.NadelDeferSupportHint
import graphql.nadel.hints.NadelDisableSharedTypesHint
import graphql.nadel.hints.NadelExecuteOnEngineSchemaHint
import graphql.nadel.hints.NadelLegacyDeferMergingHint
import graphql.nadel.hints.NadelNamespacedSubscriptionTypenameHint
import graphql.nadel.hints.NadelNewQueryFactoryHint
import graphql.nadel.hints.NadelSharedTypeRenamesHint

data class NadelExecutionHints(
    val legacyOperationNames: LegacyOperationNamesHint,
    val deferSupport: NadelDeferSupportHint,
    val sharedTypeRenames: NadelSharedTypeRenamesHint,
    val executeOnEngineSchema: NadelExecuteOnEngineSchemaHint,
    val newQueryFactory: NadelNewQueryFactoryHint,
    val disableSharedTypes: NadelDisableSharedTypesHint,
    val batchRootFields: NadelBatchRootFieldsHint,
    val batchNamespacedRootFields: NadelBatchNamespacedRootFieldsHint,
    val leaveServiceResultAloneHint : NadelLeaveServiceResultAloneHint,
    val namespacedSubscriptionTypename: NadelNamespacedSubscriptionTypenameHint,
    @Deprecated("Legacy defer compatibility only")
    val legacyDeferMerging: NadelLegacyDeferMergingHint,
) {
    /**
     * Returns a builder with the same field values as this object.
     *
     *
     * This is useful for transforming the object.
     */
    fun toBuilder(): Builder {
        return Builder(this)
    }

    class Builder {
        private var legacyOperationNames = LegacyOperationNamesHint { false }
        private var deferSupport = NadelDeferSupportHint { false }
        private var sharedTypeRenames = NadelSharedTypeRenamesHint { false }
        private var executeOnEngineSchema = NadelExecuteOnEngineSchemaHint { false }
        private var newQueryFactory = NadelNewQueryFactoryHint { false }
        private var disableSharedTypes = NadelDisableSharedTypesHint { false }
        private var batchRootFields = NadelBatchRootFieldsHint { false }
        private var batchNamespacedRootFields = NadelBatchNamespacedRootFieldsHint { false }
        private var leaveServiceResultAloneHint = NadelLeaveServiceResultAloneHint { false }
        private var namespacedSubscriptionTypename = NadelNamespacedSubscriptionTypenameHint { false }
        @Deprecated("Legacy defer compatibility only")
        private var legacyDeferMerging = NadelLegacyDeferMergingHint { false }

        constructor()

        constructor(nadelExecutionHints: NadelExecutionHints) {
            legacyOperationNames = nadelExecutionHints.legacyOperationNames
            deferSupport = nadelExecutionHints.deferSupport
            sharedTypeRenames = nadelExecutionHints.sharedTypeRenames
            executeOnEngineSchema = nadelExecutionHints.executeOnEngineSchema
            newQueryFactory = nadelExecutionHints.newQueryFactory
            disableSharedTypes = nadelExecutionHints.disableSharedTypes
            batchRootFields = nadelExecutionHints.batchRootFields
            batchNamespacedRootFields = nadelExecutionHints.batchNamespacedRootFields
            leaveServiceResultAloneHint = nadelExecutionHints.leaveServiceResultAloneHint
            namespacedSubscriptionTypename = nadelExecutionHints.namespacedSubscriptionTypename
            legacyDeferMerging = nadelExecutionHints.legacyDeferMerging
        }

        fun legacyOperationNames(flag: LegacyOperationNamesHint): Builder {
            legacyOperationNames = flag
            return this
        }

        fun deferSupport(flag: NadelDeferSupportHint): Builder {
            deferSupport = flag
            return this
        }

        fun sharedTypeRenames(flag: NadelSharedTypeRenamesHint): Builder {
            sharedTypeRenames = flag
            return this
        }

        fun executeOnEngineSchema(flag: NadelExecuteOnEngineSchemaHint): Builder {
            executeOnEngineSchema = flag
            return this
        }

        fun newQueryFactory(flag: NadelNewQueryFactoryHint): Builder {
            newQueryFactory = flag
            return this
        }

        fun disableSharedTypes(flag: NadelDisableSharedTypesHint): Builder {
            disableSharedTypes = flag
            return this
        }

        fun batchRootFields(flag: NadelBatchRootFieldsHint): Builder {
            batchRootFields = flag
            return this
        }

        fun batchNamespacedRootFields(flag: NadelBatchNamespacedRootFieldsHint): Builder {
            batchNamespacedRootFields = flag
            return this
        }

        fun leaveServiceResultAloneHint(flag: NadelLeaveServiceResultAloneHint): Builder {
            leaveServiceResultAloneHint = flag
            return this
        }

        fun namespacedSubscriptionTypename(flag: NadelNamespacedSubscriptionTypenameHint): Builder {
            namespacedSubscriptionTypename = flag
            return this
        }

        @Deprecated("Legacy defer compatibility only")
        fun legacyDeferMerging(flag: NadelLegacyDeferMergingHint): Builder {
            legacyDeferMerging = flag
            return this
        }

        fun build(): NadelExecutionHints {
            return NadelExecutionHints(
                legacyOperationNames,
                deferSupport,
                sharedTypeRenames,
                executeOnEngineSchema,
                newQueryFactory,
                disableSharedTypes,
                batchRootFields,
                batchNamespacedRootFields,
                leaveServiceResultAloneHint,
                namespacedSubscriptionTypename,
                legacyDeferMerging,
            )
        }
    }

    companion object {
        @JvmStatic
        fun newHints(): Builder {
            return Builder()
        }
    }
}
