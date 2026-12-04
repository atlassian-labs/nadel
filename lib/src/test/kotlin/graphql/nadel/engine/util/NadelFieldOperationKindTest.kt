package graphql.nadel.engine.util

import graphql.language.OperationDefinition.Operation
import graphql.normalized.ExecutableNormalizedField
import graphql.schema.idl.SchemaGenerator
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NadelFieldOperationKindTest {
    private val schema = SchemaGenerator.createdMockedSchema(
        """
            schema {
                query: ReadRoot
                mutation: WriteRoot
                subscription: EventRoot
            }
            type ReadRoot {
                value: String
            }
            type WriteRoot {
                value: String
            }
            type EventRoot {
                value: String
            }
        """.trimIndent(),
    )

    @TestFactory
    fun `infers operation kind from the schema root type`(): List<DynamicTest> {
        return listOf(
            "ReadRoot" to Operation.QUERY,
            "WriteRoot" to Operation.MUTATION,
            "EventRoot" to Operation.SUBSCRIPTION,
        ).map { (typeName, expectedKind) ->
            DynamicTest.dynamicTest(typeName) {
                // Given
                val field = makeField(listOf(typeName))

                // When
                val operationKind = field.getOperationKind(schema)

                // Then
                assertEquals(expectedKind, operationKind)
            }
        }
    }

    @TestFactory
    fun `rejects fields without exactly one recognized root type`(): List<DynamicTest> {
        return listOf(
            emptyList<String>() to "Top level field can only belong to one operation type",
            listOf("ReadRoot", "WriteRoot") to "Top level field can only belong to one operation type",
            listOf("Other") to "Type 'Other' is not one of the standard GraphQL operation types",
        ).map { (typeNames, expectedMessage) ->
            DynamicTest.dynamicTest(typeNames.toString()) {
                // Given
                val field = makeField(typeNames)

                // When
                val exception = assertFailsWith<IllegalStateException> {
                    field.getOperationKind(schema)
                }

                // Then
                assertEquals(expectedMessage, exception.message)
            }
        }
    }

    private fun makeField(objectTypeNames: List<String>): ExecutableNormalizedField {
        return ExecutableNormalizedField.newNormalizedField()
            .objectTypeNames(objectTypeNames)
            .fieldName("value")
            .level(1)
            .build()
    }
}
