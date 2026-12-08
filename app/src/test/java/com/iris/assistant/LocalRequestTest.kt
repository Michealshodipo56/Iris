package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class LocalRequestTest {
    @Test fun acceptsSimpleRequests() {
        assertEquals(LocalRequest.Open("WhatsApp"),LocalRequest.parse("Please open WhatsApp."))
        assertEquals(LocalRequest.Open("Google Maps"),LocalRequest.parse("Launch Google Maps"))
        assertEquals(LocalRequest.Open("Instagram"),LocalRequest.parse("Iris, can you take me to Instagram?"))
        assertEquals(LocalRequest.Open("WhatsApp"),LocalRequest.parse("Go to my WhatsApp app"))
        assertEquals(LocalRequest.Close("Instagram"),LocalRequest.parse("Close Instagram"))
        assertEquals(LocalRequest.Close("Instagram"),LocalRequest.parse("Could you please leave Instagram?"))
        assertEquals(LocalRequest.Open("Instagram"),LocalRequest.parse("Hey Iris, open Instagram"))
        assertEquals(LocalRequest.Open("Instagram"),LocalRequest.parse("AI Rx open Instagram", "AI Rx"))
        assertEquals(LocalRequest.Home,LocalRequest.parse("Hey Iris close this app"))
        assertEquals(LocalRequest.Deactivate,LocalRequest.parse("Hey Iris close"))
        assertEquals(LocalRequest.Deactivate,LocalRequest.parse("AI Rx close", "AI Rx"))
        assertEquals(LocalRequest.Deactivate,LocalRequest.parse("Turn off Iris"))
        assertNull(LocalRequest.parse("close"))
        assertEquals(LocalRequest.Home,LocalRequest.parse("Close this app"))
        assertEquals(LocalRequest.Back,LocalRequest.parse("Go back"))
        assertEquals(LocalRequest.Apps,LocalRequest.parse("Show installed apps"))
        assertEquals(LocalRequest.Stop,LocalRequest.parse("Cancel task"))
    }
    @Test fun supportsOfflineNavigationAndHelp() {
        assertEquals(LocalRequest.Scroll(true),LocalRequest.parse("Please scroll down."))
        assertEquals(LocalRequest.Scroll(false),LocalRequest.parse("Scroll up"))
        assertEquals(LocalRequest.CurrentApp,LocalRequest.parse("What app is open?"))
        assertEquals(LocalRequest.Help,LocalRequest.parse("What can you do?"))
        assertNull(LocalRequest.parse("Scroll down then click Send"))
    }
    @Test fun leavesCompoundRequestsToPlanner() {
        assertNull(LocalRequest.parse("Open Gmail and send a message"))
        assertNull(LocalRequest.parse("Open Termux then run a command"))
        assertNull(LocalRequest.parse("Go to Gmail and enter a chat"))
        assertNull(LocalRequest.parse("Open "))
        assertNull(LocalRequest.parse("Open " + "x".repeat(201)))
    }
}
