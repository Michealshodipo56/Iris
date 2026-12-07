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
    @Test fun customProviderDoesNotGuessEndpointFromKey() {
        val profile = ProviderCatalog.byId("custom")
        assertEquals("", profile.endpoint)
        assertNull(ModelDiscovery.url(profile.endpoint))
    }
}
