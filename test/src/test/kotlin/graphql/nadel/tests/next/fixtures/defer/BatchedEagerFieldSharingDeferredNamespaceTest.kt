package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints

class BatchedEagerFieldSharingDeferredNamespaceTest : EagerFieldSharingDeferredNamespaceTest() {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .batchNamespacedRootFields { true }
    }
}
