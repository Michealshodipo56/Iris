package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ModelDiscoveryUrlTest {
    @Test fun derivesStandardModelPathWithoutChangingOrigin() {
        assertEquals("https://example.invalid/v1/models",
            ModelDiscovery.url("https://example.invalid/v1/chat/completions"))
        assertNull(ModelDiscovery.url("https://example.invalid/custom/infer"))
        assertNull(ModelDiscovery.url("https://example.invalid/v1/chat/completions?token=x"))
        assertNull(ModelDiscovery.url("http://example.invalid/v1/chat/completions"))
    }
}
