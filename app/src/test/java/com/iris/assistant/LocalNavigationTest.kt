package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class LocalNavigationTest {
    private fun list(index: Int, forward: Boolean = true, backward: Boolean = true) =
        ScreenController.Element(index,"android.widget.ListView","",false,false,true,
            canScrollForward=forward,canScrollBackward=backward)
    private fun screen(vararg elements: ScreenController.Element) =
        ScreenController.Snapshot("example.app",1,elements.toList())
    @Test fun selectsOnlySupportedDirection() {
        assertEquals(TaskEngine.Action.Scroll(0,true),LocalNavigation.scrollTarget(screen(list(0,backward=false)),true))
        assertNull(LocalNavigation.scrollTarget(screen(list(0,backward=false)),false))
    }
    @Test fun rejectsAmbiguousOrMissingTargets() {
        assertNull(LocalNavigation.scrollTarget(screen(list(0),list(1)),true))
        assertNull(LocalNavigation.scrollTarget(null,true))
        assertNull(LocalNavigation.scrollTarget(screen(list(0).copy(editable=true)),true))
        assertNull(LocalNavigation.scrollTarget(screen(list(0).copy(role="Unknown")),true))
    }
}
