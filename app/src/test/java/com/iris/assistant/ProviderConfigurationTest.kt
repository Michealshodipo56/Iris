package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ProviderConfigurationTest {
    @Test fun acceptsStandardAndSelfHostedEndpoints() {
        assertNull(ProviderConfiguration.error("https://example.com/v1/chat/completions","example-model","key"))
        assertNull(ProviderConfiguration.error("https://ai.example.com:8443/v1/chat/completions","local-model",""))
    }
    @Test fun rejectsUnsafeOrMalformedEndpoints() {
        listOf("http://example.com","https://","https://user:secret@example.com",
            "https://example.com/?key=secret","https://example.com/#fragment",
            "https://example.com:99999","https://example.com:0").forEach {
            assertNotNull(ProviderConfiguration.error(it,"model","key"))
        }
    }
    @Test fun rejectsInvalidModelAndKey() {
        val endpoint="https://example.com/v1/chat/completions"
        assertNotNull(ProviderConfiguration.error(endpoint,"","key"))
        assertNotNull(ProviderConfiguration.error(endpoint,"a".repeat(201),"key"))
        assertNotNull(ProviderConfiguration.error(endpoint,"model","key\nother"))
        assertNotNull(ProviderConfiguration.error(endpoint,"model","a".repeat(8193)))
    }
}
