package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints

@Deprecated("Legacy defer compatibility coverage")
class DeferredGroupWithEagerMemberLegacyFactoryTest : DeferredGroupWithEagerMemberTest() {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .newQueryFactory { false }
    }
}
