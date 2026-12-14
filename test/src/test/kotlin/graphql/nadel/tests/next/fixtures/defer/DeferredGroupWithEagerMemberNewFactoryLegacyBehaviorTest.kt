package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints

class DeferredGroupWithEagerMemberNewFactoryLegacyBehaviorTest : DeferredGroupWithEagerMemberTest() {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .newQueryFactory { true }
            .legacyDeferMerging { true }
    }
}
