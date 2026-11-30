package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class ControlPolicyTest {
    private val parent = ScreenController.Element(0,"Button","",true,false,false)
    private val label = ScreenController.Element(1,"TextView","Send",false,false,false,clickTarget=0)
    private fun screen(vararg elements: ScreenController.Element) =
        ScreenController.Snapshot("example.app",1,elements.toList())
    @Test fun resolvesDirectAndLabeledChildTargets() {
        assertEquals(0,ControlPolicy.clickIndex(screen(parent,label),0))
        assertEquals(0,ControlPolicy.clickIndex(screen(parent,label),1))
    }
    @Test fun rejectsUnboundOrInvalidControls() {
        assertNull(ControlPolicy.clickIndex(screen(parent,label.copy(clickTarget=null)),1))
        assertNull(ControlPolicy.clickIndex(screen(parent,label.copy(clickTarget=20)),1))
        assertNull(ControlPolicy.clickIndex(screen(parent,label.copy(label="")),1))
        assertNull(ControlPolicy.clickIndex(screen(parent.copy(editable=true),label),1))
        assertNull(ControlPolicy.clickIndex(screen(parent.copy(clickable=false),label),1))
        assertNull(ControlPolicy.clickIndex(screen(parent,label),2))
    }
}
