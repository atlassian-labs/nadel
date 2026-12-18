package graphql.nadel.tests.next

import com.tngtech.archunit.base.DescribedPredicate
import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import graphql.nadel.tests.legacy.NadelLegacyIntegrationTest
import graphql.nadel.tests.next.fixtures.basic.HiddenFieldHintOff
import graphql.nadel.tests.next.fixtures.basic.HiddenFieldHintOn
import graphql.nadel.tests.next.fixtures.defer.ComprehensiveDeferQueryWithDifferentServiceCalls
import graphql.nadel.tests.next.fixtures.defer.MultipleDeferWithDifferentServiceCalls
import graphql.nadel.tests.next.fixtures.defer.transforms.MultipleRenameTransformsInsideAndOutsideDefer
import graphql.nadel.tests.next.fixtures.defer.transforms.MultipleRenamedFieldsAreDeferredTogether
import graphql.nadel.tests.next.fixtures.defer.transforms.MultipleSeparateDefersWithTransforms
import graphql.nadel.tests.next.fixtures.defer.transforms.RenameInnerFieldInsideDefer
import graphql.nadel.tests.next.fixtures.execution.BasicUnionExecutionTestBase
import graphql.nadel.tests.next.fixtures.execution.HiddenUnionMembersTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.allvisible.AllImplementationsVisibleTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.hiddenmembership.HiddenImplementationTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.multiinterface.MultiInterfaceHiddenImplTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.renames.RenamedAncestorTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.renames.RenamedHiddenImplTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.underlyingonly.UnderlyingOnlyImplementationTestBase
import graphql.nadel.tests.next.fixtures.execution.interfaceexpansion.union.UnionHiddenMemberTestBase
import graphql.nadel.tests.next.fixtures.hydration.defer.HydrationDeferForwardsErrors
import graphql.nadel.tests.next.fixtures.hydration.defer.HydrationDeferInList
import graphql.nadel.tests.next.fixtures.hydration.defer.HydrationDeferIsDisabled
import graphql.nadel.tests.next.fixtures.instrumentation.Instrumentation
import graphql.nadel.tests.next.fixtures.introspection.GoodFaithIntrospectionTestBase
import graphql.nadel.tests.next.fixtures.introspection.IntrospectionDeferSupportTestBase
import graphql.nadel.tests.next.fixtures.namespaced.NamespacedSubscriptionTypename
import graphql.nadel.tests.next.fixtures.rename.RenamedTopLevelTestBase
import graphql.nadel.tests.next.fixtures.stub.StubFieldOnInterfaceOutputTest_IdOnly
import graphql.nadel.tests.next.fixtures.stub.StubFieldOnInterfaceOutputTest_Id_KeyTask
import graphql.nadel.tests.next.fixtures.stub.StubFieldOnInterfaceOutputTest_KeyOnIssue
import graphql.nadel.tests.next.fixtures.stub.StubFieldOnInterfaceOutputTest_KeyOnIssueAndTask
import graphql.nadel.tests.next.fixtures.stub.StubFieldOnInterfaceOutputTest_KeyOnTask
import graphql.nadel.tests.next.fixtures.validation.QueryValidationTestBase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class NadelIntegrationTestArchTest {
    // Existing violations to be renamed later. Do not add to this list.
    private val exemptions = listOf(
        HiddenFieldHintOff::class,
        HiddenFieldHintOn::class,
        ComprehensiveDeferQueryWithDifferentServiceCalls::class,
        MultipleDeferWithDifferentServiceCalls::class,
        MultipleRenameTransformsInsideAndOutsideDefer::class,
        MultipleRenamedFieldsAreDeferredTogether::class,
        MultipleSeparateDefersWithTransforms::class,
        RenameInnerFieldInsideDefer::class,
        BasicUnionExecutionTestBase::class,
        HiddenUnionMembersTestBase::class,
        AllImplementationsVisibleTestBase::class,
        HiddenImplementationTestBase::class,
        MultiInterfaceHiddenImplTestBase::class,
        RenamedAncestorTestBase::class,
        RenamedHiddenImplTestBase::class,
        UnderlyingOnlyImplementationTestBase::class,
        UnionHiddenMemberTestBase::class,
        HydrationDeferForwardsErrors::class,
        HydrationDeferInList::class,
        HydrationDeferIsDisabled::class,
        Instrumentation::class,
        GoodFaithIntrospectionTestBase::class,
        IntrospectionDeferSupportTestBase::class,
        NamespacedSubscriptionTypename::class,
        RenamedTopLevelTestBase::class,
        StubFieldOnInterfaceOutputTest_IdOnly::class,
        StubFieldOnInterfaceOutputTest_Id_KeyTask::class,
        StubFieldOnInterfaceOutputTest_KeyOnIssue::class,
        StubFieldOnInterfaceOutputTest_KeyOnIssueAndTask::class,
        StubFieldOnInterfaceOutputTest_KeyOnTask::class,
        QueryValidationTestBase::class,
    )

    @Test
    fun `NadelIntegrationTest implementations are suffixed with Test`() {
        val importedClasses = ClassFileImporter()
            .importPackages("graphql.nadel.tests")

        classes()
            .that()
            .areAssignableTo(NadelIntegrationTest::class.java)
            .and()
            .areNotAssignableFrom(NadelIntegrationTest::class.java)
            .and()
            .areNotAssignableTo(NadelLegacyIntegrationTest::class.java)
            .and(
                DescribedPredicate.not(
                    DescribedPredicate.describe("exempt from naming rule") { javaClass: JavaClass ->
                        exemptions.any { it.java.name == javaClass.name }
                    },
                ),
            )
            .should()
            .haveSimpleNameEndingWith("Test")
            .check(importedClasses)
    }

    @Test
    fun `exemptions are only for classes that still violate the naming rule`() {
        // Given
        val fixedExemptions = exemptions
            .filter { it.java.simpleName.endsWith("Test") }
            .map { it.java.name }

        // Then
        assertEquals(emptyList(), fixedExemptions)
    }
}
