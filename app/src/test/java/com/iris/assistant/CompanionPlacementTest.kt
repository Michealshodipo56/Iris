package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class CompanionPlacementTest {
    @Test fun dragPositionRestoresAtSameSize() {
        val saved=CompanionPlacement.save(100,300,360,800,72)
        assertEquals(CompanionPlacement.PixelPosition(100,300),CompanionPlacement.restore(saved,360,800,72))
    }
    @Test fun rightEdgeStaysAtRightEdgeAfterRotationAndResize() {
        val saved=CompanionPlacement.save(288,364,360,800,72)
        assertEquals(CompanionPlacement.PixelPosition(712,136),CompanionPlacement.restore(saved,800,360,88))
    }
    @Test fun clampsInvalidAndOffscreenPositions() {
        assertEquals(CompanionPlacement.PixelPosition(0,728),CompanionPlacement.restore(CompanionPlacement.Position(-1f,2f),360,800,72))
        val invalid=CompanionPlacement.restore(CompanionPlacement.Position(Float.NaN,Float.POSITIVE_INFINITY),360,800,72)
        assertTrue(invalid.x in 0..288 && invalid.y in 0..728)
        assertEquals(CompanionPlacement.PixelPosition(0,0),CompanionPlacement.restore(CompanionPlacement.Position(1f,1f),40,40,72))
    }
}
