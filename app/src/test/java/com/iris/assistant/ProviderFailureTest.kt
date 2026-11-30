package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ProviderFailureTest {
    @Test fun mapsHttpStatusToSafeMessage() {
        assertEquals(ProviderFailure.Kind.AUTH,ProviderFailure.fromHttp(401))
        assertEquals(ProviderFailure.Kind.AUTH,ProviderFailure.fromHttp(403))
        assertEquals(ProviderFailure.Kind.MODEL,ProviderFailure.fromHttp(404))
        assertEquals(ProviderFailure.Kind.LIMIT,ProviderFailure.fromHttp(429))
        assertEquals(ProviderFailure.Kind.SERVER,ProviderFailure.fromHttp(503))
        assertEquals(ProviderFailure.Kind.REQUEST,ProviderFailure.fromHttp(400))
    }
    @Test fun neverDisplaysRawExceptionText() {
        val sensitive = "private API key or endpoint"
        assertFalse(ProviderFailure.describe(java.io.IOException(sensitive)).contains(sensitive))
        assertFalse(ProviderFailure.describe(IllegalArgumentException(sensitive)).contains(sensitive))
        assertEquals(ProviderFailure.Kind.TIMEOUT.userMessage,ProviderFailure.describe(java.net.SocketTimeoutException(sensitive)))
    }
}
