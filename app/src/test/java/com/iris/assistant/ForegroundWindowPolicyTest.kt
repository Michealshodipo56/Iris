package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class ForegroundWindowPolicyTest {
    private val iris = "com.iris.assistant"
    private fun app(id: Int = 1, active: Boolean = true, focused: Boolean = true) =
        ForegroundWindowPolicy.Window(id,"example.app",ForegroundWindowPolicy.Kind.APPLICATION,0,active,focused)
    private fun cover(kind: ForegroundWindowPolicy.Kind, pkg: String = iris) =
        ForegroundWindowPolicy.Window(3,pkg,kind,10,true,true)
    @Test fun selectsApplicationBehindNonFocusableCompanion() {
        val robot = cover(ForegroundWindowPolicy.Kind.IRIS_OVERLAY).copy(active=false,focused=false)
        assertEquals(1,ForegroundWindowPolicy.select(listOf(app(),robot),iris))
    }
    @Test fun ignoresKeyboardAndOwnFocusedPanelWithSingleApplication() {
        for (kind in listOf(ForegroundWindowPolicy.Kind.INPUT_METHOD,ForegroundWindowPolicy.Kind.IRIS_OVERLAY)) {
            assertEquals(1,ForegroundWindowPolicy.select(listOf(app(active=false,focused=false),cover(kind)),iris))
        }
    }
    @Test fun rejectsSystemSurfaceOtherOverlayAndOwnSettings() {
        assertNull(ForegroundWindowPolicy.select(listOf(app(),cover(ForegroundWindowPolicy.Kind.OTHER,"com.android.systemui")),iris))
        assertNull(ForegroundWindowPolicy.select(listOf(app(),cover(ForegroundWindowPolicy.Kind.OTHER,"other.assistant")),iris))
        assertNull(ForegroundWindowPolicy.select(listOf(app().copy(packageName=iris)),iris))
    }
    @Test fun doesNotGuessBackgroundOrSplitScreenWindow() {
        assertNull(ForegroundWindowPolicy.select(listOf(app(active=false,focused=false)),iris))
        assertNull(ForegroundWindowPolicy.select(listOf(app(),app(2)),iris))
        assertNull(ForegroundWindowPolicy.select(listOf(app(active=false,focused=false),app(2,false,false),
            cover(ForegroundWindowPolicy.Kind.INPUT_METHOD)),iris))
    }
    @Test fun choosesOnlyEngagedAppInSplitScreen() {
        assertEquals(1,ForegroundWindowPolicy.select(listOf(app(),app(2,false,false)),iris))
    }
    @Test fun emptyObservationNeverSelectsAWindow() {
        assertNull(ForegroundWindowPolicy.select(emptyList(),iris))
    }
}
