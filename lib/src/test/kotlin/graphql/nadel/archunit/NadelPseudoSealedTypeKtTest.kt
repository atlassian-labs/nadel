package graphql.nadel.archunit

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import graphql.Scalars.GraphQLString
import graphql.language.DirectiveDefinition
import graphql.language.DirectiveExtensionDefinition
import graphql.language.EnumTypeDefinition
import graphql.language.EnumTypeExtensionDefinition
import graphql.language.InputObjectTypeDefinition
import graphql.language.InputObjectTypeExtensionDefinition
import graphql.language.InterfaceTypeDefinition
import graphql.language.InterfaceTypeExtensionDefinition
import graphql.language.ListType
import graphql.language.NonNullType
import graphql.language.ObjectTypeDefinition
import graphql.language.ObjectTypeExtensionDefinition
import graphql.language.SDLDefinition
import graphql.language.SDLNamedDefinition
import graphql.language.ScalarTypeDefinition
import graphql.language.ScalarTypeExtensionDefinition
import graphql.language.SchemaDefinition
import graphql.language.SchemaExtensionDefinition
import graphql.language.Type
import graphql.language.TypeDefinition
import graphql.language.TypeName
import graphql.language.UnionTypeDefinition
import graphql.language.UnionTypeExtensionDefinition
import graphql.nadel.engine.util.whenType
import graphql.schema.GraphQLEnumType
import graphql.schema.GraphQLFieldsContainer
import graphql.schema.GraphQLInputObjectType
import graphql.schema.GraphQLInputType
import graphql.schema.GraphQLInterfaceType
import graphql.schema.GraphQLList
import graphql.schema.GraphQLNamedInputType
import graphql.schema.GraphQLNamedOutputType
import graphql.schema.GraphQLNamedType
import graphql.schema.GraphQLNonNull
import graphql.schema.GraphQLObjectType
import graphql.schema.GraphQLOutputType
import graphql.schema.GraphQLScalarType
import graphql.schema.GraphQLTypeReference
import graphql.schema.GraphQLUnionType
import graphql.schema.GraphQLUnmodifiedType
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Tests that expected implementations of GraphQL Java classes have not changed.
 */
class NadelPseudoSealedTypeKtTest {
    private val schemaClasses = ClassFileImporter()
        .withImportOption(ImportOption.DoNotIncludeTests())
        .importPackages("graphql.schema", "graphql.language")

    @Test
    fun `whenType(GraphQLFieldsContainer)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLFieldsContainer::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLInterfaceType::class,
                GraphQLObjectType::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(GraphQLNamedInputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLNamedInputType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLEnumType::class,
                GraphQLInputObjectType::class,
                GraphQLScalarType::class,
                // Should almost never be used though
                GraphQLTypeReference::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(GraphQLNamedOutputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLNamedOutputType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLEnumType::class,
                GraphQLInterfaceType::class,
                GraphQLObjectType::class,
                GraphQLScalarType::class,
                GraphQLUnionType::class,
                // Should almost never be used though
                GraphQLTypeReference::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(GraphQLNamedType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLNamedType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLEnumType::class,
                GraphQLInputObjectType::class,
                GraphQLInterfaceType::class,
                GraphQLObjectType::class,
                GraphQLScalarType::class,
                GraphQLUnionType::class,
                // Should almost never be used though
                GraphQLTypeReference::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenUnmodifiedType(GraphQLOutputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLOutputType::class.java)
            .and()
            .areAssignableTo(GraphQLUnmodifiedType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLEnumType::class,
                GraphQLInterfaceType::class,
                GraphQLObjectType::class,
                GraphQLScalarType::class,
                GraphQLUnionType::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenUnmodifiedType(GraphQLInputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLInputType::class.java)
            .and()
            .areAssignableTo(GraphQLUnmodifiedType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLEnumType::class,
                GraphQLInputObjectType::class,
                GraphQLScalarType::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(GraphQLInputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLInputType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLList::class,
                GraphQLNonNull::class,
                GraphQLEnumType::class,
                GraphQLInputObjectType::class,
                GraphQLScalarType::class,
                // Should almost never be used though
                GraphQLTypeReference::class,
            )
            .check(schemaClasses)

        classes()
            .that()
            .areAssignableTo(GraphQLInputType::class.java)
            .and()
            .areNotAssignableTo(GraphQLList::class.java)
            .and()
            .areNotAssignableTo(GraphQLNonNull::class.java)
            .and()
            .areNotInterfaces()
            .should()
            .beAssignableTo(GraphQLNamedType::class.java)
            .andShould()
            .beAssignableTo(GraphQLNamedInputType::class.java)
            .check(schemaClasses)
    }

    @Test
    fun `whenType(GraphQLOutputType)`() {
        classes()
            .that()
            .areAssignableTo(GraphQLOutputType::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                GraphQLList::class,
                GraphQLNonNull::class,
                GraphQLEnumType::class,
                GraphQLInterfaceType::class,
                GraphQLObjectType::class,
                GraphQLScalarType::class,
                GraphQLUnionType::class,
                // Should almost never be used though
                GraphQLTypeReference::class,
            )
            .check(schemaClasses)

        classes()
            .that()
            .areAssignableTo(GraphQLOutputType::class.java)
            .and()
            .areNotAssignableTo(GraphQLList::class.java)
            .and()
            .areNotAssignableTo(GraphQLNonNull::class.java)
            .and()
            .areNotInterfaces()
            .should()
            .beAssignableTo(GraphQLNamedType::class.java)
            .andShould()
            .beAssignableTo(GraphQLNamedOutputType::class.java)
            .check(schemaClasses)
    }

    @TestFactory
    fun `input type dispatch preserves wrappers and named types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: GraphQLInputType,
            val expected: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val type = testCase.input

            // When
            val (branch, dispatchedType) = type.whenType(
                listType = { "list" to it },
                nonNull = { "nonNull" to it },
                unmodifiedInputType = { "unmodified" to it },
            )

            // Then
            assertEquals(testCase.expected, branch)
            assertSame(type, dispatchedType)
        }

        return listOf(
            TestCase(
                name = "list of non-null strings",
                input = GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString)),
                expected = "list",
            ),
            TestCase(
                name = "non-null list of strings",
                input = GraphQLNonNull.nonNull(GraphQLList.list(GraphQLString)),
                expected = "nonNull",
            ),
            TestCase(
                name = "scalar",
                input = GraphQLString,
                expected = "unmodified",
            ),
            TestCase(
                name = "enum",
                input = GraphQLEnumType.newEnum().name("Status").value("ACTIVE").build(),
                expected = "unmodified",
            ),
            TestCase(
                name = "input object",
                input = GraphQLInputObjectType.newInputObject()
                    .name("Input")
                    .field { it.name("value").type(GraphQLString) }
                    .build(),
                expected = "unmodified",
            ),
            TestCase(
                name = "type reference",
                input = GraphQLTypeReference.typeRef("Input"),
                expected = "unmodified",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @TestFactory
    fun `output type dispatch preserves wrappers and named types`(): List<DynamicTest> {
        data class TestCase(
            val name: String,
            val input: GraphQLOutputType,
            val expected: String,
        )

        fun execute(testCase: TestCase) {
            // Given
            val type = testCase.input

            // When
            val (branch, dispatchedType) = type.whenType(
                listType = { "list" to it },
                nonNull = { "nonNull" to it },
                unmodifiedOutputType = { "unmodified" to it },
            )

            // Then
            assertEquals(testCase.expected, branch)
            assertSame(type, dispatchedType)
        }

        val objectType = GraphQLObjectType.newObject()
            .name("Object")
            .field { it.name("value").type(GraphQLString) }
            .build()

        return listOf(
            TestCase(
                name = "list of non-null strings",
                input = GraphQLList.list(GraphQLNonNull.nonNull(GraphQLString)),
                expected = "list",
            ),
            TestCase(
                name = "non-null list of strings",
                input = GraphQLNonNull.nonNull(GraphQLList.list(GraphQLString)),
                expected = "nonNull",
            ),
            TestCase(
                name = "scalar",
                input = GraphQLString,
                expected = "unmodified",
            ),
            TestCase(
                name = "enum",
                input = GraphQLEnumType.newEnum().name("Status").value("ACTIVE").build(),
                expected = "unmodified",
            ),
            TestCase(
                name = "interface",
                input = GraphQLInterfaceType.newInterface()
                    .name("Node")
                    .field { it.name("value").type(GraphQLString) }
                    .build(),
                expected = "unmodified",
            ),
            TestCase(
                name = "object",
                input = objectType,
                expected = "unmodified",
            ),
            TestCase(
                name = "union",
                input = GraphQLUnionType.newUnionType().name("Result").possibleType(objectType).build(),
                expected = "unmodified",
            ),
            TestCase(
                name = "type reference",
                input = GraphQLTypeReference.typeRef("Object"),
                expected = "unmodified",
            ),
        ).map { testCase ->
            DynamicTest.dynamicTest(testCase.name) {
                execute(testCase)
            }
        }
    }

    @Test
    fun `whenType(Type)`() {
        classes()
            .that()
            .areAssignableTo(Type::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                ListType::class,
                NonNullType::class,
                TypeName::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(AnySDLDefinition)`() {
        classes()
            .that()
            .areAssignableTo(SDLDefinition::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                DirectiveDefinition::class,
                DirectiveExtensionDefinition::class,
                EnumTypeDefinition::class,
                EnumTypeExtensionDefinition::class,
                InputObjectTypeDefinition::class,
                InputObjectTypeExtensionDefinition::class,
                InterfaceTypeDefinition::class,
                InterfaceTypeExtensionDefinition::class,
                ObjectTypeDefinition::class,
                ObjectTypeExtensionDefinition::class,
                ScalarTypeDefinition::class,
                ScalarTypeExtensionDefinition::class,
                SchemaDefinition::class,
                SchemaExtensionDefinition::class,
                UnionTypeDefinition::class,
                UnionTypeExtensionDefinition::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(AnySDLNamedDefinition)`() {
        classes()
            .that()
            .areAssignableTo(SDLNamedDefinition::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                DirectiveDefinition::class,
                DirectiveExtensionDefinition::class,
                EnumTypeDefinition::class,
                EnumTypeExtensionDefinition::class,
                InputObjectTypeDefinition::class,
                InputObjectTypeExtensionDefinition::class,
                InterfaceTypeDefinition::class,
                InterfaceTypeExtensionDefinition::class,
                ObjectTypeDefinition::class,
                ObjectTypeExtensionDefinition::class,
                ScalarTypeDefinition::class,
                ScalarTypeExtensionDefinition::class,
                UnionTypeDefinition::class,
                UnionTypeExtensionDefinition::class,
            )
            .check(schemaClasses)
    }

    @Test
    fun `whenType(TypeDefinition)`() {
        classes()
            .that()
            .areAssignableTo(TypeDefinition::class.java)
            .and()
            .areNotInterfaces()
            .equalsExactly(
                EnumTypeDefinition::class,
                EnumTypeExtensionDefinition::class,
                InputObjectTypeDefinition::class,
                InputObjectTypeExtensionDefinition::class,
                InterfaceTypeDefinition::class,
                InterfaceTypeExtensionDefinition::class,
                ObjectTypeDefinition::class,
                ObjectTypeExtensionDefinition::class,
                ScalarTypeDefinition::class,
                ScalarTypeExtensionDefinition::class,
                UnionTypeDefinition::class,
                UnionTypeExtensionDefinition::class,
            )
            .check(schemaClasses)
    }
}
