package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class TaskEngineIntegrationTest {
    private class FakeDevice : DeviceControls, ApplicationControls {
        var snapshot: ScreenController.Snapshot? = screen("chat.example")
        val calls = mutableListOf<String>()
        var accept = true
        companion object {
            fun screen(pkg: String, window: Int = 1) = ScreenController.Snapshot(pkg,window,
                listOf(ScreenController.Element(0,"EditText","",true,true,false,focused=true,canSubmit=true)))
        }
        override fun observe() = snapshot
        override fun open(name: String): Boolean {
            calls.add("open:$name")
            if (accept) snapshot = screen(name)
            return accept
        }
        override fun click(snapshot: ScreenController.Snapshot,index: Int) = execute("click")
        override fun longPress(snapshot: ScreenController.Snapshot,index: Int) = execute("longPress")
        override fun submitEditor(snapshot: ScreenController.Snapshot,index: Int) = execute("submit")
        override fun selectAll(snapshot: ScreenController.Snapshot,index: Int) = execute("select")
        override fun type(snapshot: ScreenController.Snapshot,index: Int,text: String) = execute("type:$text")
        override fun scroll(snapshot: ScreenController.Snapshot,index: Int,forward: Boolean) = execute("scroll")
        override fun clipboard(snapshot: ScreenController.Snapshot,index: Int,operation: String) = execute(operation)
        override fun swipe(snapshot: ScreenController.Snapshot,direction: String) = execute("swipe")
        override fun back() = execute("back")
        override fun home() = execute("home")
        private fun execute(action: String): Boolean { calls.add(action); return accept }
    }
    @Test fun crossAppWorkflowRequiresApprovalAndVerification() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Copy an example command, open terminal, paste, submit, and return")
        val actions = listOf(TaskEngine.Action.Clipboard(0,"copy"),TaskEngine.Action.Open("terminal.example"),
            TaskEngine.Action.Clipboard(0,"paste"),TaskEngine.Action.SubmitEditor(0),TaskEngine.Action.Open("chat.example"))
        actions.forEachIndexed { index,action ->
            assertEquals(TaskEngine.State.AWAITING_CONFIRMATION,engine.propose(action,engine.observe()))
            assertEquals(index,device.calls.size)
            assertEquals(TaskEngine.State.VERIFYING,engine.approve())
            assertEquals(index+1,device.calls.size)
            assertEquals(TaskEngine.State.VERIFYING,engine.approve())
            assertEquals(index+1,device.calls.size)
            assertEquals(TaskEngine.State.RUNNING,engine.verified(true))
        }
        assertEquals(listOf("copy","open:terminal.example","paste","submit","open:chat.example"),device.calls)
        assertEquals(TaskEngine.State.AWAITING_CONFIRMATION,engine.propose(TaskEngine.Action.Finish,engine.observe()))
        assertEquals(TaskEngine.State.COMPLETED,engine.approve())
    }
    @Test fun changedScreenRequiresNewApprovalWithoutDispatch() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Test editor")
        engine.propose(TaskEngine.Action.SubmitEditor(0),engine.observe())
        device.snapshot = FakeDevice.screen("chat.example",2)
        assertEquals(TaskEngine.State.RUNNING,engine.approve())
        assertTrue(device.calls.isEmpty())
        engine.propose(TaskEngine.Action.SubmitEditor(0),engine.observe())
        device.snapshot = FakeDevice.screen("other.example")
        assertEquals(TaskEngine.State.BLOCKED,engine.approve())
        assertTrue(device.calls.isEmpty())
    }
    @Test fun uncertainSubmissionIsNeverRetried() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Submit one sample")
        engine.propose(TaskEngine.Action.SubmitEditor(0),engine.observe())
        assertEquals(TaskEngine.State.VERIFYING,engine.approve())
        assertEquals(TaskEngine.State.BLOCKED,engine.verified(false))
        assertEquals(TaskEngine.State.BLOCKED,engine.propose(TaskEngine.Action.SubmitEditor(0),engine.observe()))
        assertEquals(TaskEngine.State.BLOCKED,engine.approve())
        assertEquals(listOf("submit"),device.calls)
    }
    @Test fun cancellationInvalidatesPendingProposal() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Test")
        engine.propose(TaskEngine.Action.Click(0),engine.observe())
        engine.cancel()
        assertEquals(TaskEngine.State.CANCELLED,engine.approve())
        assertTrue(device.calls.isEmpty())
    }
    @Test fun boundedWaitDoesNotDispatchAndStopsAtBudget() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Observe a loading screen")
        repeat(4) {
            assertEquals(TaskEngine.State.AWAITING_CONFIRMATION,engine.propose(TaskEngine.Action.Wait(30),engine.observe()))
            assertEquals(TaskEngine.State.VERIFYING,engine.approve())
            assertTrue(device.calls.isEmpty())
            assertEquals(TaskEngine.State.RUNNING,engine.verified(true))
        }
        assertEquals(TaskEngine.State.BLOCKED,engine.propose(TaskEngine.Action.Wait(1),engine.observe()))
        assertTrue(device.calls.isEmpty())
    }
    @Test fun waitCannotResumeAfterCancellation() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Wait for loading")
        engine.propose(TaskEngine.Action.Wait(10),engine.observe())
        engine.approve()
        engine.cancel()
        assertEquals(TaskEngine.State.CANCELLED,engine.verified(true))
        assertTrue(device.calls.isEmpty())
    }
    @Test fun dispatchFailureStopsTask() {
        val device = FakeDevice()
        val engine = TaskEngine(device,device)
        engine.start("Test")
        device.accept = false
        engine.propose(TaskEngine.Action.Click(0),engine.observe())
        assertEquals(TaskEngine.State.BLOCKED,engine.approve())
        assertEquals(listOf("click"),device.calls)
    }
    @Test fun generalQuestionCompletesWithoutForegroundScreenOrDeviceAction() {
        val device = FakeDevice().apply { snapshot=null }
        val engine = TaskEngine(device,device)
        engine.start("Explain an API")
        val answer = TaskEngine.Action.Report("An API lets software communicate.")
        assertNull(ProposalPolicy.rejection(answer,engine.observe()))
        assertEquals(TaskEngine.State.AWAITING_CONFIRMATION,engine.propose(answer,engine.observe()))
        assertEquals(TaskEngine.State.COMPLETED,engine.approve())
        assertTrue(device.calls.isEmpty())
    }
}
