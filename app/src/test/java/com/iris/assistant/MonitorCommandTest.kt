package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class MonitorCommandTest {
    @Test fun exactLabelAndDuration() {
        assertEquals(MonitorCommand.Request(MonitorCommand.Mode.EITHER,"Download complete",15),
            MonitorCommand.parse("Notify me when \"Download complete\" for 15 minutes"))
        assertEquals(MonitorCommand.Request(MonitorCommand.Mode.NOTIFICATION,"Done",30),
            MonitorCommand.parse("watch notification Done"))
        assertEquals(MonitorCommand.Mode.SCREEN,MonitorCommand.parse("watch Done")?.mode)
    }
    @Test fun invalidRequests() {
        assertNull(MonitorCommand.parse("watch Done for 121 minutes"))
        assertNull(MonitorCommand.parse("watch Done for 0 minutes"))
        assertNull(MonitorCommand.parse("watch \"\""))
        assertTrue(MonitorCommand.isWatch("notify me when"))
        assertFalse(MonitorCommand.isWatch("open Gmail"))
    }
}
