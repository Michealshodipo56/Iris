package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ProposalPolicyTest {
    private val field = ScreenController.Element(0,"EditText","",true,true,false,
        focused=true,canSubmit=true,canSelectAll=true,canPaste=true)
    private val list = ScreenController.Element(1,"ListView","",false,false,true,canScrollForward=true)
    private val screen = ScreenController.Snapshot("example.app",1,listOf(field,list))
    @Test fun permitsOnlyAdvertisedControls() {
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.SubmitEditor(0),screen))
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.Clipboard(0,"paste"),screen))
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.Scroll(1,true),screen))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Scroll(1,false),screen))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Click(4),screen))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Clipboard(0,"copy"),screen))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.LongPress(0),screen))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Type(1,"example"),screen))
    }
    @Test fun missingScreenDoesNotAuthorizeDeviceInteraction() {
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.Open("Calculator"),null))
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.Blocked("No screen"),null))
        assertNull(ProposalPolicy.rejection(TaskEngine.Action.Report("An API lets programs communicate"),null))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Click(0),null))
        assertNotNull(ProposalPolicy.rejection(TaskEngine.Action.Home,null))
    }
}
