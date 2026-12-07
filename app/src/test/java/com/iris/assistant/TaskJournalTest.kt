package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class TaskJournalTest {
    @Test fun blocksThirdIdenticalAttemptOnSameScreen() {
        val journal = TaskJournal()
        val action = TaskEngine.Action.Click(0)
        val screen = ScreenController.Snapshot("example.app",1,emptyList())
        assertTrue(journal.record(action,screen))
        assertTrue(journal.record(action,screen))
        assertFalse(journal.record(action,screen))
        assertTrue(journal.record(action,screen.copy(windowId=2)))
        journal.reset()
        assertTrue(journal.record(action,screen))
    }
    @Test fun historyIsBoundedAndRedactsText() {
        val journal = TaskJournal()
        repeat(15) { journal.outcome(TaskEngine.Action.Type(0,"private text"),true) }
        assertEquals(15,journal.verifiedCount)
        assertEquals(12,journal.context().split("; ").size)
        assertFalse(journal.context().contains("private text"))
        assertTrue(journal.context().contains("control #0"))
        journal.reset()
        assertEquals(0,journal.verifiedCount)
        assertEquals("",journal.context())
    }
    @Test fun terminalMessagesAreRedactedFromJournal() {
        val journal = TaskJournal()
        journal.outcome(TaskEngine.Action.Report("private result"),true)
        journal.outcome(TaskEngine.Action.Blocked("private blocker"),false)
        assertFalse(journal.context().contains("private"))
    }
    @Test fun failedActionDoesNotIncreaseVerifiedCount() {
        val journal = TaskJournal()
        journal.outcome(TaskEngine.Action.Back,false)
        assertEquals(0,journal.verifiedCount)
        assertEquals("back: not verified",journal.context())
    }
}
