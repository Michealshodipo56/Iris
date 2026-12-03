package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class CommandDraftTest {
    @Test fun keepsTextUntilExplicitSubmission() {
        val draft=CommandDraft()
        draft.update("  Open Calculator  ")
        assertEquals("  Open Calculator  ",draft.text)
        assertEquals("Open Calculator",draft.consume())
        assertEquals("",draft.text)
        assertNull(draft.consume())
    }
    @Test fun blankInputNeverSubmits() {
        val draft=CommandDraft()
        draft.update(" \n ")
        assertNull(draft.consume())
        draft.clear()
        assertEquals("",draft.text)
    }
    @Test fun limitsInputAndClearsPrivateText() {
        val draft=CommandDraft()
        draft.update("x".repeat(CommandDraft.MAX_LENGTH+50))
        assertEquals(CommandDraft.MAX_LENGTH,draft.text.length)
        draft.clear()
        assertNull(draft.consume())
    }
}
