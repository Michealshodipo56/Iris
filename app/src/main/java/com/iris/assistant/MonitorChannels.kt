package com.iris.assistant

object MonitorChannels {
    data class Selection(val screen: Boolean,val notification: Boolean) {
        fun description(): String = when {
            screen && notification -> "screen and notifications"
            notification -> "notifications"
            screen -> "foreground screen"
            else -> "unavailable"
        }
    }
    fun resolve(mode: MonitorCommand.Mode,notificationReady: Boolean): Selection = when(mode) {
        MonitorCommand.Mode.SCREEN -> Selection(true,false)
        MonitorCommand.Mode.NOTIFICATION -> Selection(false,notificationReady)
        MonitorCommand.Mode.EITHER -> Selection(true,notificationReady)
    }
}
