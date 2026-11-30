package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class MonitorChannelsTest {
    @Test fun eitherUsesBothChannelsWhenAvailable() {
        assertEquals(MonitorChannels.Selection(true,true),MonitorChannels.resolve(MonitorCommand.Mode.EITHER,true))
        assertEquals(MonitorChannels.Selection(true,false),MonitorChannels.resolve(MonitorCommand.Mode.EITHER,false))
    }
    @Test fun explicitModeDoesNotSilentlyChangeChannels() {
        assertEquals(MonitorChannels.Selection(true,false),MonitorChannels.resolve(MonitorCommand.Mode.SCREEN,true))
        assertEquals(MonitorChannels.Selection(false,true),MonitorChannels.resolve(MonitorCommand.Mode.NOTIFICATION,true))
        assertEquals(MonitorChannels.Selection(false,false),MonitorChannels.resolve(MonitorCommand.Mode.NOTIFICATION,false))
    }
    @Test fun malformedWatchesAreRejected() {
        assertNull(MonitorCommand.parse("watch notification"))
        assertNull(MonitorCommand.parse("watch done for 1000 minutes"))
        assertNull(MonitorCommand.parse("watch done for 9999999999999999999 minutes"))
        assertNull(MonitorCommand.parse("watch \"unfinished"))
        assertEquals(15,MonitorCommand.parse("notify me when \"Download complete\" for 15 minutes")?.minutes)
    }
}
