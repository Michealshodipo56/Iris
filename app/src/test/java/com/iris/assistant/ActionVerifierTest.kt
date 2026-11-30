package com.iris.assistant

import org.junit.Test
import org.junit.Assert.assertEquals

class ActionVerifierTest {
    private fun snapshot(pkg: String = "example.app", label: String = "", window: Int = 1) =
        ScreenController.Snapshot(pkg,window,listOf(ScreenController.Element(0,"EditText",label,true,true,false)))
    @Test fun openRequiresExpectedPackage() {
        val action = TaskEngine.Action.Open("Example")
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(action,null,snapshot(),"example.app"))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,null,snapshot(),"other.app"))
    }
    @Test fun typeRequiresExactChangedTextAndSameWindow() {
        val action = TaskEngine.Action.Type(0,"hello")
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(action,snapshot(),snapshot(label="hello")))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,snapshot(),snapshot(label="hello",window=2)))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,snapshot(label="hello"),snapshot(label="hello")))
    }
    @Test fun clickAndSwipeCannotBeVerifiedFromScreenChangeAlone() {
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(TaskEngine.Action.Click(0),snapshot(),snapshot(label="new")))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(TaskEngine.Action.Swipe("up"),snapshot(),snapshot(label="new")))
    }
}
