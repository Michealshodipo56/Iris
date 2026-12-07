package com.iris.assistant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProviderPreferencesDeviceTest {
    @Test fun savesOnlyEndpointAndModelAndSupportsForget() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = ProviderPreferences(context)
        preferences.clear()
        try {
            preferences.save("https://example.com/v1/chat/completions","test-model")
            assertEquals(ProviderPreferences.Fields("https://example.com/v1/chat/completions","test-model"),
                ProviderPreferences(context).load())
            assertEquals(ProviderPreferences(context).load(),ProviderPreferences(context).load("custom"))
            assertEquals(setOf("endpoint","model"),context.getSharedPreferences("iris_provider",Context.MODE_PRIVATE).all.keys)
            preferences.clear()
            assertNull(ProviderPreferences(context).load())
        } finally { preferences.clear() }
    }
    @Test fun refusesCredentialBearingEndpoint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = ProviderPreferences(context)
        preferences.clear()
        try {
            assertTrue(runCatching { preferences.save("https://example.com/?token=secret","test-model") }.isFailure)
            assertNull(preferences.load())
        } finally { preferences.clear() }
    }
}
