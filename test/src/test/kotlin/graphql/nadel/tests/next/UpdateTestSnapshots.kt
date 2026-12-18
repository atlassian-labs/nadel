package graphql.nadel.tests.next

import com.google.common.reflect.ClassPath
import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.asTypeName
import com.squareup.kotlinpoet.buildCodeBlock
import graphql.ExecutionResult
import graphql.incremental.DelayedIncrementalPartialResult
import graphql.nadel.engine.util.JsonMap
import graphql.nadel.tests.jsonObjectMapper
import graphql.nadel.tests.withPrettierPrinter
import io.kotest.mpp.newInstanceNoArgConstructor
import javassist.bytecode.ClassFile
import java.io.DataInputStream
import java.io.File
import kotlin.reflect.KClass

// For navigation so you can search up UpdateTestSnapshots
private typealias UpdateTestSnapshots = Unit

suspend inline fun <reified T : NadelIntegrationTest> update() {
    return update(T::class)
}

suspend fun <T : NadelIntegrationTest> update(klass: KClass<T>) {
    main(klass.qualifiedName!!)
}

private suspend fun main(vararg args: String) {
    val sourceRoot = File("test/src/test/kotlin/")
    require(sourceRoot.exists() && sourceRoot.isDirectory)

    // Each arg targets tests to (re)generate. An arg can be an exact test class FQN, or a
    // package/folder prefix that matches every test in that package and its subpackages
    // (recursively). Filesystem-style paths are accepted and converted to a package prefix.
    val targets = args.map(::toPackagePrefix)

    getTestSnapshotGroups(getTestClassSequence(), targets)
        .mapValues { (_, classes) ->
            classes.associateWith { klass ->
                println("Loading ${klass.qualifiedName}")
                klass.newInstanceNoArgConstructor()
            }
        }
        .forEach { (sourceFile, tests) ->
            try {
                val capturedTests = tests.entries.associate { (klass, test) ->
                    println("Recording ${klass.qualifiedName}")
                    klass.asClassName() to test.capture()
                }

                writeTestSnapshotClasses(
                    sourceFile = sourceFile,
                    capturedTests = capturedTests,
                    sourceRoot = sourceRoot,
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
}

internal data class TestSourceFile(
    val packageName: String,
    val name: String,
)

internal fun getTestSnapshotGroups(
    testClasses: Sequence<KClass<out NadelIntegrationTest>>,
    targets: List<String>,
): Map<TestSourceFile, List<KClass<out NadelIntegrationTest>>> {
    return testClasses
        .groupBy(::getTestSourceFile)
        .filter { (sourceFile, classes) ->
            if (targets.isEmpty()) {
                classes.any { klass ->
                    classForNameOrNull(getSnapshotClassName(klass.asClassName()).reflectionName()) == null
                }
            } else {
                classes.any { klass ->
                    val fqn = klass.qualifiedName!!
                    val sourceFqn = "${sourceFile.packageName}.${sourceFile.name.removeSuffix(".kt")}"
                    targets.any { fqn == it || fqn.startsWith("$it.") || sourceFqn == it }
                }
            }
        }
        .mapValues { (_, classes) ->
            classes.sortedBy(::getTestSourceLine)
        }
}

private fun getTestSourceFile(klass: KClass<out NadelIntegrationTest>): TestSourceFile {
    val sourceFileName = requireNotNull(getTestClassFile(klass).sourceFile) {
        "No source file recorded for ${klass.qualifiedName}"
    }
    return TestSourceFile(klass.asClassName().packageName, sourceFileName)
}

private fun getTestSourceLine(klass: KClass<out NadelIntegrationTest>): Int {
    return requireNotNull(
        getTestClassFile(klass).methods
            .filter { it.isConstructor }
            .map { it.getLineNumber(0) }
            .filter { it > 0 }
            .minOrNull(),
    ) {
        "No constructor source line recorded for ${klass.qualifiedName}"
    }
}

private fun getTestClassFile(klass: KClass<out NadelIntegrationTest>): ClassFile {
    val classFilePath = "/${klass.java.name.replace('.', '/')}.class"
    return requireNotNull(klass.java.getResourceAsStream(classFilePath)) {
        "Cannot read class file for ${klass.qualifiedName}"
    }.use { stream ->
        ClassFile(DataInputStream(stream))
    }
}

fun writeTestSnapshotClass(
    testClassName: ClassName,
    captured: TestExecutionCapture,
    sourceRoot: File,
) {
    writeTestSnapshotClasses(
        sourceFile = TestSourceFile(testClassName.packageName, testClassName.simpleName + ".kt"),
        capturedTests = mapOf(testClassName to captured),
        sourceRoot = sourceRoot,
    )
}

internal fun writeTestSnapshotClasses(
    sourceFile: TestSourceFile,
    capturedTests: Map<ClassName, TestExecutionCapture>,
    sourceRoot: File,
) {
    require(capturedTests.isNotEmpty())
    val outputFile = FileSpec.builder(sourceFile.packageName, getSnapshotName(sourceFile.name.removeSuffix(".kt")))
        .indent(' '.toString().repeat(4))
        .addFileComment(FORMATTER_OFF)
        .addFunction(makeUpdateSnapshotFunction(capturedTests.keys.first()))
        .apply {
            capturedTests.forEach { (testClassName, captured) ->
                addType(makeTestSnapshotClass(testClassName, captured))
            }
        }
        .build()
        .writeTo(sourceRoot)

    // Fixes shitty indentation
    outputFile
        .writeText(
            outputFile.readText()
                .replace(
                    "            ),\n            )\n",
                    "            ),\n        )\n",
                )
                .replace(
                    "            \"\"\".trimMargin(),\n            )\n",
                    "            \"\"\".trimMargin(),\n        )\n",
                ),
        )

    capturedTests.keys.forEach { testClassName ->
        val snapshotClassName = getSnapshotClassName(testClassName)
        val oldFile = File(sourceRoot, "${snapshotClassName.packageName.replace('.', '/')}/${snapshotClassName.simpleName}.kt")
        if (oldFile != outputFile && oldFile.exists()) {
            check(oldFile.delete()) { "Could not delete old snapshot file $oldFile" }
        }
    }
}

fun getSnapshotClassName(className: ClassName): ClassName {
    return ClassName(className.packageName, getSnapshotName(className.simpleName))
}

private fun getSnapshotName(name: String): String {
    val suffix = if (name.contains(" ") || name.none(Char::isUpperCase)) {
        " snapshot"
    } else {
        "Snapshot"
    }

    return name + suffix
}

fun makeUpdateSnapshotFunction(testClassName: ClassName): FunSpec {
    return FunSpec.builder("main")
        .addModifiers(KModifier.PRIVATE, KModifier.SUSPEND)
        .addCode("graphql.nadel.tests.next.update<%T>()", testClassName)
        .build()
}

private fun getTestClassSequence(): Sequence<KClass<out NadelIntegrationTest>> {
    return ClassPath.from(ClassLoader.getSystemClassLoader())
        .getTopLevelClassesRecursive("graphql.nadel.tests")
        .asSequence()
        .map {
            it.load().kotlin
        }
        .filterNot {
            it.isAbstract
        }
        .mapNotNull {
            it.asSubclassOfOrNull()
        }
}

private fun makeTestSnapshotClass(
    testClassName: ClassName,
    captured: TestExecutionCapture,
): TypeSpec {
    return TypeSpec.classBuilder(getSnapshotClassName(testClassName))
        .superclass(TestSnapshot::class)
        .addKdoc("This class is generated. Do NOT modify.\n\nRefer to [graphql.nadel.tests.next.UpdateTestSnapshots]")
        .addAnnotation(AnnotationSpec.builder(Suppress::class).addMember("%S", "unused").build())
        .addProperty(makeServiceCallsProperty(captured))
        .addProperty(makeNadelResultProperty(captured))
        .build()
}

private fun makeServiceCallsProperty(captured: TestExecutionCapture): PropertySpec {
    val listOf = MemberName("kotlin.collections", "listOf")
    val callsType = List::class.asClassName().parameterizedBy(ExpectedServiceCall::class.asTypeName())

    // override val calls: List<ExpectedServiceCall> = listOf(…)
    val executionInput = captured.executionInput!!
    return PropertySpec.builder(TestSnapshot::calls.name, callsType)
        .addModifiers(KModifier.OVERRIDE)
        .addKdoc(
            "Query\n\n```graphql\n%L\n```\n\nVariables\n\n```json\n%L\n```",
            executionInput.query,
            jsonObjectMapper.withPrettierPrinter().writeValueAsString(executionInput.variables),
        )
        .initializer(
            buildCodeBlock {
                add("%M", listOf)
                add("(\n")
                captured.calls
                    // Calls can appear out of order (e.g. parallel calls) so sort it here to ensure a consistent output
                    .sortedWith(
                        compareBy(
                            { it.service },
                            { it.query },
                            {
                                jsonObjectMapper.writeValueAsString(it.variables)
                            },
                        )
                    )
                    .forEach { call ->
                        add(makeConstructorInvocationToExpectedServiceCall(call))
                        add(",\n")
                    }
                add(")")
            },
        )
        .build()
}

private fun makeNadelResultProperty(captured: TestExecutionCapture): PropertySpec {
    val listOfJsonStringsMember = MemberName("graphql.nadel.tests.next", "listOfJsonStrings")

    val combinedResult = combineExecutionResults(
        result = captured.result?.toSpecification() as JsonMap,
        incrementalResults = captured.delayedResults
            .map {
                it.toSpecification()
            },
    )

    // override val result: ExpectedNadelResult = …
    return PropertySpec.builder(TestSnapshot::result.name, ExpectedNadelResult::class)
        .addModifiers(KModifier.OVERRIDE)
        .initializer(
            buildCodeBlock {
                // Invoke constructor
                add("%T", ExpectedNadelResult::class)
                add("(\n")

                add("result = %S,\n", captured.result?.let(::writeResultJson))

                add("delayedResults = %M", listOfJsonStringsMember)
                add("(\n")
                indented {
                    captured.delayedResults
                        .map(::writeResultJson)
                        .sorted() // Delayed results are not in deterministic order, so we sort them so the output is consistent
                        .forEach { json ->
                            add("%S", json)
                            add(",\n")
                        }
                }
                add("),\n")

                add(")")
            },
        )
        .addKdoc("```json\n%L\n```", jsonObjectMapper.withPrettierPrinter().writeValueAsString(combinedResult))
        .build()
}

private fun makeConstructorInvocationToExpectedServiceCall(call: TestExecutionCapture.Call): CodeBlock {
    val listOfJsonStringsMember = MemberName("graphql.nadel.tests.next", "listOfJsonStrings")

    return buildCodeBlock {
        add("%T", ExpectedServiceCall::class.asClassName())
        add("(\n")
        indented {
            ExpectedServiceCall::query.name
            add("%L = %S,\n", ExpectedServiceCall::service.name, call.service)
            add("%L = %S,\n", ExpectedServiceCall::query.name, call.query.replaceIndent(" "))
            add("%L = %S,\n", ExpectedServiceCall::variables.name, writeResultJson(call.variables))
            add("%L = %S,\n", ExpectedServiceCall::result.name, writeResultJson(call.result))

            add("delayedResults = %M", listOfJsonStringsMember)
            add("(\n")
            indented {
                call.delayedResults
                    .map(::writeResultJson)
                    .sorted() // Delayed results are not in deterministic order, so we sort them so the output is consistent
                    .forEach { json ->
                        add("%S", json)
                        add(",\n")
                    }
            }
            add("),\n")
        }
        add(")")
    }
}

private fun writeResultJson(result: JsonMap): String {
    if (result.isEmpty()) {
        return "{}"
    }

    return jsonObjectMapper
        .withPrettierPrinter()
        .writeValueAsString(result)
        .replaceIndent(" ")
}

private fun writeResultJson(result: ExecutionResult): String {
    return writeResultJson(result.toSpecification())
}

private fun writeResultJson(result: DelayedIncrementalPartialResult): String {
    return writeResultJson(result.toSpecification())
}

/**
 * Normalizes a target arg into a package prefix.
 *
 * Accepts either a dotted FQN/package (used as-is) or a filesystem path (e.g. copied from the
 * IDE, absolute or relative) which is stripped to below the source root and dotted.
 */
internal fun toPackagePrefix(arg: String): String {
    if ('/' !in arg) {
        return arg.removeSuffix(".kt")
    }

    return arg
        .substringAfter("test/src/test/kotlin/")
        .removeSuffix(".kt")
        .trim('/')
        .replace('/', '.')
}

private fun classForNameOrNull(name: String): Class<*>? {
    return try {
        Class.forName(name)
    } catch (_: ClassNotFoundException) {
        null
    }
}

/**
 * Don't declare this as one string, it will turn off the formatter.
 *
 * Just don't touch it.
 */
private const val FORMATTER_OFF = "@formatter" + ":off"
