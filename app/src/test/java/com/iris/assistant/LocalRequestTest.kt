package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class LocalRequestTest {
    @Test fun acceptsSimpleRequests() {
        assertEquals(LocalRequest.Open("WhatsApp"),LocalRequest.parse("Please open WhatsApp."))
        assertEquals(LocalRequest.Open("Google Maps"),LocalRequest.parse("Launch Google Maps"))
        assertEquals(LocalRequest.Home,LocalRequest.parse("Close this app"))
        assertEquals(LocalRequest.Back,LocalRequest.parse("Go back"))
        assertEquals(LocalRequest.Apps,LocalRequest.parse("Show installed apps"))
        assertEquals(LocalRequest.Stop,LocalRequest.parse("Cancel task"))
    }
    @Test fun leavesCompoundRequestsToPlanner() {
        assertNull(LocalRequest.parse("Open Gmail and send a message"))
        assertNull(LocalRequest.parse("Open Termux then run a command"))
        assertNull(LocalRequest.parse("Open "))
        assertNull(LocalRequest.parse("Open " + "x".repeat(201)))
    }
}
