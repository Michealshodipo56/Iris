package com.iris.assistant

import org.junit.Assert.*
import org.junit.Test

class AppNameResolverTest {
    private val apps = listOf(
        AppLauncher.App("WhatsApp","example.whatsapp"),
        AppLauncher.App("Google Maps","example.maps"),
        AppLauncher.App("Notes","example.notes"),
        AppLauncher.App("Notes","example.othernotes")
    )
    @Test fun resolvesExactOrSpokenLabel() {
        assertEquals("example.whatsapp",AppNameResolver.resolve("whats app",apps))
        assertEquals("example.maps",AppNameResolver.resolve(" GOOGLE MAPS ",apps))
        assertEquals("example.maps",AppNameResolver.resolve("Google-Maps",apps))
        assertEquals("example.othernotes",AppNameResolver.resolve("example.othernotes",apps))
    }
    @Test fun neverGuessesPartialOrAmbiguousNames() {
        assertNull(AppNameResolver.resolve("Notes",apps))
        assertNull(AppNameResolver.resolve("Maps",apps))
        assertNull(AppNameResolver.resolve("!!!",apps))
        assertNull(AppNameResolver.resolve("Unknown",apps))
    }
    @Test fun listsPackageNamesForAmbiguousApps() {
        val names = AppNameResolver.displayNames(apps + apps[1])
        assertTrue(names.contains("Notes (example.notes)"))
        assertTrue(names.contains("Notes (example.othernotes)"))
        assertEquals(1,names.count { it == "Google Maps" })
        assertEquals("example.notes",AppNameResolver.resolve("example.notes",apps))
    }
    @Test fun duplicateLauncherActivitiesDoNotMakeOneAppAmbiguous() {
        assertEquals("example.maps",AppNameResolver.resolve("Google Maps",apps+apps[1]))
    }
}
