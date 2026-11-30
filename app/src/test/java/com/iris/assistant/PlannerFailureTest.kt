package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class PlannerFailureTest {
    @Test fun explainsAuthenticationAndLimits() {
        assertTrue(PlannerFailure.fromHttp(401).publicReason.contains("authentication"))
        assertTrue(PlannerFailure.fromHttp(429).publicReason.contains("limit"))
        assertTrue(PlannerFailure.fromHttp(503).publicReason.contains("unavailable"))
    }
    @Test fun errorMessagesDoNotExposePrivateExceptionText() {
        assertFalse(PlannerFailure.describe(IllegalArgumentException("private-token")).contains("private-token"))
        assertFalse(PlannerFailure.describe(java.net.SocketTimeoutException("private-host")).contains("private-host"))
    }
}
