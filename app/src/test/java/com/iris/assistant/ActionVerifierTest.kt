package com.iris.assistant

import org.junit.Test
import org.junit.Assert.assertEquals

class ActionVerifierTest {
    private fun snapshot(pkg: String = "example.app", label: String = "", window: Int = 1) =
        ScreenController.Snapshot(pkg,window,listOf(ScreenController.Element(0,"EditText",label,true,true,false,textDigest=ScreenController.digest(label))))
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
    @Test fun verifiesLongTextWithoutRelyingOnTruncatedLabel() {
        val text = "a".repeat(2000)
        val after = snapshot(label=text.take(500)).let {
            it.copy(elements=listOf(it.elements[0].copy(textDigest=ScreenController.digest(text))))
        }
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(TaskEngine.Action.Type(0,text),snapshot(),after))
    }
    @Test fun routinePolicyRejectsUnexpectedControlsAndDirections() {
        val list = ScreenController.Element(0,"android.widget.ListView","",false,false,true,canScrollForward=true)
        val screen = ScreenController.Snapshot("example.app",1,listOf(list))
        assertEquals(true,RoutinePolicy.allows(TaskEngine.Action.Scroll(0,true),screen))
        assertEquals(false,RoutinePolicy.allows(TaskEngine.Action.Scroll(0,false),screen))
        assertEquals(false,RoutinePolicy.allows(TaskEngine.Action.Click(0),screen))
        assertEquals(false,RoutinePolicy.allows(TaskEngine.Action.Scroll(0,true),screen.copy(elements=listOf(list.copy(role="SeekBar")))))
    }
    @Test fun selectionRequiresFullRangeAndUnchangedText() {
        val before = snapshot(label="sample")
        val after = before.copy(elements=listOf(before.elements[0].copy(focused=true,textLength=6,selectionStart=0,selectionEnd=6)))
        val action = TaskEngine.Action.SelectAll(0)
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(action,before,after))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,before,after.copy(elements=listOf(after.elements[0].copy(selectionEnd=3)))))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,before,after.copy(elements=listOf(after.elements[0].copy(resourceId="other")))))
    }
    @Test fun scrollRequiresMatchingEventEvidence() {
        val list = ScreenController.Element(0,"ListView","old",false,false,true,canScrollForward=true,bounds="0 0 100 100")
        val before = ScreenController.Snapshot("example.app",1,listOf(list))
        val after = before.copy(elements=listOf(list.copy(label="new")))
        val action = TaskEngine.Action.Scroll(0,true)
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(action,before,after))
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(action,before,after,scrollEvidence=true))
    }
    @Test fun clickAndSwipeCannotBeVerifiedFromScreenChangeAlone() {
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(TaskEngine.Action.Click(0),snapshot(),snapshot(label="new")))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(TaskEngine.Action.Swipe("up"),snapshot(),snapshot(label="new")))
    }
    @Test fun focusingEditableFieldIsTheOnlyAutomaticallyVerifiedClick() {
        val before = snapshot(label="draft")
        val focused = before.copy(elements=listOf(before.elements[0].copy(focused=true)))
        val click = TaskEngine.Action.Click(0)
        assertEquals(true,RoutinePolicy.allows(click,before))
        assertEquals(ActionVerifier.Result.VERIFIED,ActionVerifier.verify(click,before,focused))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(click,before,focused.copy(windowId=2)))
        assertEquals(ActionVerifier.Result.UNKNOWN,ActionVerifier.verify(click,before,focused.copy(elements=listOf(focused.elements[0].copy(textDigest="changed")))))
        assertEquals(false,RoutinePolicy.allows(click,focused))
    }
}
