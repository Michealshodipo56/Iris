package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class RequestCancellationTest {
    @Test fun disconnectsAllInFlightRequestsOnce() {
        val requests=RequestCancellation()
        val token=requests.token()
        var calls=0
        assertTrue(requests.register(token) { calls++ })
        requests.cancel(); requests.cancel()
        assertEquals(1,calls)
        assertFalse(requests.isCurrent(token))
    }
    @Test fun closesConnectionRegisteredAfterCancellation() {
        val requests=RequestCancellation()
        val old=requests.token()
        requests.cancel()
        var disconnected=false
        assertFalse(requests.register(old) { disconnected=true })
        assertTrue(disconnected)
    }
    @Test fun completedConnectionIsReleasedAndNewTaskIsIndependent() {
        val requests=RequestCancellation()
        var calls=0
        val disconnect: () -> Unit = { calls++ }
        requests.register(requests.token(),disconnect)
        requests.release(disconnect)
        requests.cancel()
        assertEquals(0,calls)
        assertTrue(requests.register(requests.token(),disconnect))
        requests.cancel()
        assertEquals(1,calls)
    }
    @Test fun brokenDisconnectDoesNotPreventOtherCancellation() {
        val requests=RequestCancellation()
        var closed=false
        requests.register(requests.token()) { error("already closed") }
        requests.register(requests.token()) { closed=true }
        requests.cancel()
        assertTrue(closed)
    }
}
