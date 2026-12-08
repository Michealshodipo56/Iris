package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class VoiceAutoDispatchTest {
    @Test fun sendsOnlyOfflineSingleStepRequests() {
        assertEquals("Hey Iris open WhatsApp",VoiceAutoDispatch.command("Hey Iris open WhatsApp","Hey Iris"))
        assertEquals("AI Rx close this app",VoiceAutoDispatch.command("AI Rx close this app","AI Rx"))
        assertEquals("turn off Iris",VoiceAutoDispatch.command("close","Hey Iris"))
        assertNull(VoiceAutoDispatch.command("open Gmail and delete my emails","Hey Iris"))
        assertNull(VoiceAutoDispatch.command("","Hey Iris"))
    }
}
