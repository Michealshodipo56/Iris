package com.iris.assistant

import org.junit.Test
import org.junit.Assert.*

class ControlReportTest {
    @Test fun reportsCapabilitiesWithoutPrivateText() {
        val field = ScreenController.Element(0,"EditText","private message",true,true,false,
            textDigest="secretDigest",resourceId="sample:id/editor",focused=true,canSubmit=true)
        val report = ControlReport.format(ScreenController.Snapshot("example.app",1,listOf(field)))
        assertTrue(report.contains("submit=true"))
        assertTrue(report.contains("sample:id/editor"))
        assertFalse(report.contains("private message"))
        assertFalse(report.contains("secretDigest"))
    }
}
