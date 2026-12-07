package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ProviderCatalogTest {
    @Test fun builtInRoutesExposeDiscoverableModelsOnSecureOrigins() {
        ProviderCatalog.profiles.filter { it.id != "custom" }.forEach { profile ->
            assertNull(ProviderConfiguration.error(profile.endpoint, "example-model", "test-key"))
            assertNotNull(ModelDiscovery.url(profile.endpoint))
            assertTrue(profile.needsKey)
        }
    }
    @Test fun freeModelsComeFirstWithoutDroppingOtherProvidersModels() {
        val result = ModelDiscovery.names("""{"data":[{"id":"paid/model"},{"id":"free/model:free"},{"id":"paid/model"}]}""")
        assertEquals(listOf("free/model:free", "paid/model"), result)
    }
}
