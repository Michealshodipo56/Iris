package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class EditorPolicyTest {
    private val field = ScreenController.Element(0,"EditText","",false,true,false,focused=true,canSubmit=true,canSelectAll=true)
    private fun screen(element: ScreenController.Element) =
        ScreenController.Snapshot("example.app",1,listOf(element))

    @Test fun allowsAdvertisedCapabilitiesOnFocusedEditor() {
        assertTrue(EditorPolicy.canSubmit(screen(field),0))
        assertTrue(EditorPolicy.canSelectAll(screen(field),0))
    }
    @Test fun rejectsUnfocusedOrUnsupportedEditors() {
        assertFalse(EditorPolicy.canSubmit(screen(field.copy(focused=false)),0))
        assertFalse(EditorPolicy.canSubmit(screen(field.copy(editable=false)),0))
        assertFalse(EditorPolicy.canSubmit(screen(field.copy(canSubmit=false)),0))
        assertFalse(EditorPolicy.canSelectAll(screen(field.copy(canSelectAll=false)),0))
        assertFalse(EditorPolicy.canSelectAll(screen(field),2))
    }
}
