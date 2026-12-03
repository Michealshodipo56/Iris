package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class VoiceRequestGateTest {
    private val screen=ScreenController.Snapshot("example.app",7,emptyList())
    @Test fun consumesOnlyOnce() {
        val gate=VoiceRequestGate()
        val request=gate.begin(5,screen)
        assertEquals(request,gate.consume(request.id) { it == 5L })
        assertNull(gate.consume(request.id) { true })
    }
    @Test fun newerReviewAndCancellationInvalidateOldRequests() {
        val gate=VoiceRequestGate()
        val old=gate.begin(1,screen)
        val recent=gate.begin(2,screen)
        assertNull(gate.consume(old.id) { true })
        assertNull(gate.consume(recent.id) { it == 3L })
        gate.cancel(old.id)
        assertEquals(recent,gate.consume(recent.id) { it == 2L })
        val request=gate.begin(3,screen)
        gate.clear()
        assertNull(gate.consume(request.id) { true })
    }
    @Test fun checksOriginWithoutRetainingScreenContent() {
        val request=VoiceRequestGate().begin(1,screen)
        assertTrue(VoiceRequestGate.originMatches(request,screen))
        assertFalse(VoiceRequestGate.originMatches(request,screen.copy(windowId=8)))
        assertFalse(VoiceRequestGate.originMatches(request,screen.copy(packageName="another.app")))
        assertFalse(VoiceRequestGate.originMatches(request,null))
        assertFalse(VoiceRequestGate.originMatches(VoiceRequestGate().begin(1,null),screen))
    }
    @Test fun identifiersAreUniqueAcrossServiceInstances() {
        assertNotEquals(VoiceRequestGate().begin(1,screen).id,VoiceRequestGate().begin(1,screen).id)
    }
}
