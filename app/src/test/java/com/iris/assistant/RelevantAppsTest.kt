package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class RelevantAppsTest {
    private val apps = listOf(AppLauncher.App("Calculator","example.calculator"),
        AppLauncher.App("Gmail","example.mail"),AppLauncher.App("Private Health","example.health"))
    @Test fun includesOnlyUserNamedAppsAndRecognizableMailSuffix() {
        assertEquals(listOf(apps[0]),RelevantApps.forGoal("Please open Calculator then go back",apps))
        assertEquals(listOf(apps[1]),RelevantApps.forGoal("Open my mail",apps))
        assertEquals(listOf(apps[2]),RelevantApps.forGoal("Open example.health",apps))
    }
    @Test fun unrelatedGoalsDoNotDiscloseInventory() {
        assertTrue(RelevantApps.forGoal("Read this screen and explain it",apps).isEmpty())
        assertTrue(RelevantApps.forGoal("show apps",apps).isEmpty())
        assertTrue(RelevantApps.forGoal("open an app",apps).isEmpty())
    }
    @Test fun boundsAndDeduplicatesMatches() {
        val many = (0..20).map { AppLauncher.App("Mail $it","example.mail$it") }
        assertEquals(8,RelevantApps.forGoal("mail",many+many).size)
    }
}
