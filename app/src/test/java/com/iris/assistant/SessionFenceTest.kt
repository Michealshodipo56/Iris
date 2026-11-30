package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class SessionFenceTest {
    @Test fun newerCommandInvalidatesEarlierCallback() {
        val fence = SessionFence()
        val first = fence.advance()
        assertTrue(fence.isCurrent(first))
        val second = fence.advance()
        assertFalse(fence.isCurrent(first))
        assertTrue(fence.isCurrent(second))
    }
    @Test fun cancellationInvalidatesAllOutstandingCallbacks() {
        val fence = SessionFence()
        val token = fence.advance()
        fence.advance()
        fence.advance()
        assertFalse(fence.isCurrent(token))
    }
}
