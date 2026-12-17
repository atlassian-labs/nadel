package graphql.nadel.tests.next.fixtures.defer

import graphql.nadel.NadelExecutionHints
import org.junit.jupiter.api.Disabled

@Disabled("GraphQL Java executes overlapping deferred fields eagerly, triggering Nadel accumulator data loss")
class DeferredGroupWithEagerMemberNewFactoryTest : DeferredGroupWithEagerMemberTest() {
    override fun makeExecutionHints(): NadelExecutionHints.Builder {
        return super.makeExecutionHints()
            .newQueryFactory { true }
    }
}
