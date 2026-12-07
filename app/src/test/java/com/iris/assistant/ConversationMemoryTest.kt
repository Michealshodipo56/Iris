package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ConversationMemoryTest {
    @Test fun followUpsSeeRecentConversationAndClearRemovesIt() {
        val memory = ConversationMemory()
        memory.remember("What is an API?", "A way for software to communicate.")
        assertTrue(memory.context().contains("What is an API?"))
        assertTrue(memory.context().contains("A way for software"))
        memory.clear()
        assertEquals("", memory.context())
    }

    @Test fun historyAndEntrySizesAreBounded() {
        val memory = ConversationMemory()
        repeat(6) { memory.remember("question $it", "answer $it") }
        assertFalse(memory.context().contains("question 0"))
        assertTrue(memory.context().contains("question 5"))
        memory.remember("q".repeat(2000), "a".repeat(3000))
        assertFalse(memory.context().contains("q".repeat(1201)))
        assertFalse(memory.context().contains("a".repeat(2001)))
    }
}
