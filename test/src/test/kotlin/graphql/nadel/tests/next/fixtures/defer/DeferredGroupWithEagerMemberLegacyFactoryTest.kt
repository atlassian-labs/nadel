package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints

class DeferredGroupWithEagerMemberLegacyFactoryTest : DeferredGroupWithEagerMemberTest() {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .newQueryFactory { false }
    }
}
