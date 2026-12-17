package graphql.nadel.tests.hooks

import graphql.nadel.schema.NeverWiringFactory
import graphql.nadel.tests.EngineTestHook
import graphql.nadel.tests.UseHook
import graphql.scalars.ExtendedScalars
import graphql.schema.GraphQLScalarType
import graphql.schema.idl.ScalarWiringEnvironment

class NeverWiringFactoryWithExtendedJsonScalar : NeverWiringFactory() {
    override fun providesScalar(environment: ScalarWiringEnvironment): Boolean {
        val scalarName: String? = environment.scalarTypeDefinition?.name
        return scalarName == ExtendedScalars.Json.name
    }

    override fun getScalar(environment: ScalarWiringEnvironment): GraphQLScalarType? {
        return when (environment.scalarTypeDefinition?.name) {
            ExtendedScalars.Json.name -> ExtendedScalars.Json
            else -> null
        }
    }
}

@UseHook
class `inlined-json-arguments` : EngineTestHook {
    override val wiringFactory = NeverWiringFactoryWithExtendedJsonScalar()
}

@UseHook
class `input-object-with-json-field` : EngineTestHook {
    override val wiringFactory = NeverWiringFactoryWithExtendedJsonScalar()
}

@UseHook
class `primitive-json-arguments` : EngineTestHook {
    override val wiringFactory = NeverWiringFactoryWithExtendedJsonScalar()
}

@UseHook
class `primitive-json-arguments-variables` : EngineTestHook {
    override val wiringFactory = NeverWiringFactoryWithExtendedJsonScalar()
}

open class JsonScalarHook : EngineTestHook {
    override val wiringFactory = NeverWiringFactoryWithExtendedJsonScalar()
}

@UseHook
class `inlined-all-arguments` : JsonScalarHook()

@UseHook
class `inlined-all-arguments-with-mixed-literals-and-variables` : JsonScalarHook()

@UseHook
class `inlined-all-arguments-with-renamed-field` : JsonScalarHook()

@UseHook
class `inlined-all-arguments-with-renamed-field-input-is-wrapped-in-a-list` : JsonScalarHook()

@UseHook
class `complex-identified-by-with-rename` : JsonScalarHook()
