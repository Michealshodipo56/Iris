package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class RecoveryPolicyTest {
    private val screen = ScreenController.Snapshot("example.app",1,emptyList())
    private val action = TaskEngine.Action.Click(0)
    @Test fun onlyUnchangedScreenProceeds() {
        assertEquals(RecoveryPolicy.Decision.PROCEED, RecoveryPolicy.decide(action,screen,screen,0))
        assertEquals(RecoveryPolicy.Decision.REPLAN, RecoveryPolicy.decide(action,screen,screen.copy(windowId=2),0))
    }
    @Test fun changedAppOrMissingObservationBlocks() {
        assertEquals(RecoveryPolicy.Decision.BLOCK, RecoveryPolicy.decide(action,screen,screen.copy(packageName="other.app"),0))
        assertEquals(RecoveryPolicy.Decision.BLOCK, RecoveryPolicy.decide(action,screen,null,0))
        assertEquals(RecoveryPolicy.Decision.BLOCK, RecoveryPolicy.decide(action,null,screen,0))
    }
    @Test fun conversationalAnswerDoesNotRequireAnObservedWindow() {
        assertEquals(RecoveryPolicy.Decision.PROCEED,
            RecoveryPolicy.decide(TaskEngine.Action.Report("Hello"),null,null,0))
        assertEquals(RecoveryPolicy.Decision.BLOCK,
            RecoveryPolicy.decide(TaskEngine.Action.Finish,null,null,0))
    }
    @Test fun recoveryBudgetIsBounded() {
        assertEquals(RecoveryPolicy.Decision.REPLAN, RecoveryPolicy.decide(action,screen,screen.copy(windowId=2),2))
        assertEquals(RecoveryPolicy.Decision.BLOCK, RecoveryPolicy.decide(action,screen,screen.copy(windowId=2),3))
    }
}
