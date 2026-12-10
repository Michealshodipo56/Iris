package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ProviderIdentificationTest {
    @Test fun recognizesOnlyDistinctProviderSignatures() {
        assertEquals("openrouter",ProviderCatalog.identify("sk-or-v1-example")?.id)
        assertEquals("groq",ProviderCatalog.identify("gsk_example")?.id)
        assertEquals("gemini",ProviderCatalog.identify("AIza-example")?.id)
        assertEquals("openai",ProviderCatalog.identify("sk-proj-example")?.id)
    }

    @Test fun ambiguousAndUnknownKeysRequireExplicitProviderChoice() {
        listOf("sk-example","opaque-key","","gsk","sk-or-v1", "AIz").forEach {
            assertNull(ProviderCatalog.identify(it))
        }
    }
}
