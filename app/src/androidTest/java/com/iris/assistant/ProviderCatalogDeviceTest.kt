package com.iris.assistant

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProviderCatalogDeviceTest {
    @Test fun encryptedKeySurvivesStoreRecreationAndCanBeForgotten() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val secrets = ProviderSecrets(context)
        secrets.clear("gemini")
        try {
            secrets.save("gemini", "device-test-key")
            assertEquals("device-test-key", ProviderSecrets(context).load("gemini"))
            assertFalse(context.getSharedPreferences("iris_provider_secrets",0).all.values.any { it == "device-test-key" })
        } finally { secrets.clear("gemini") }
        assertNull(ProviderSecrets(context).load("gemini"))
    }
    @Test fun modelDiscoveryDeduplicatesAndRanksFreeChoices() {
        val result = ModelDiscovery.names("""{"data":[{"id":"paid/model"},{"id":"free/model:free"},{"id":"paid/model"}]}""")
        assertEquals(listOf("free/model:free", "paid/model"), result)
    }
}
