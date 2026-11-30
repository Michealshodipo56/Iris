package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class ScrollEvidenceTest {
    private val expected = ScrollEvidence.Expected("example.app",1,"ListView","list","0 0 100 100",true,1000)
    private val event = ScrollEvidence.Event("example.app",1,"ListView","list","0 0 100 100",1200,0,40)
    @Test fun matchesOnlyExpectedSourceAndDirection() {
        assertTrue(ScrollEvidence.matches(expected,event))
        assertFalse(ScrollEvidence.matches(expected,event.copy(window=2)))
        assertFalse(ScrollEvidence.matches(expected,event.copy(resourceId="other")))
        assertFalse(ScrollEvidence.matches(expected,event.copy(time=999)))
        assertFalse(ScrollEvidence.matches(expected,event.copy(time=5001)))
        assertFalse(ScrollEvidence.matches(expected,event.copy(dy=-40)))
        assertFalse(ScrollEvidence.matches(expected,event.copy(dx=-1,dy=-1)))
        assertTrue(ScrollEvidence.matches(expected.copy(forward=false),event.copy(dy=-40)))
    }
}
