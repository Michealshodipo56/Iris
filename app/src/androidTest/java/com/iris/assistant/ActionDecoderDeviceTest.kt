package com.iris.assistant

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class ActionDecoderDeviceTest {
    @Test fun permitsOneExactMarkdownEnvelope() {
        assertEquals(TaskEngine.Action.Back,ActionDecoder.decode("```json\n{\"action\":\"back\"}\n```"))
        assertEquals(TaskEngine.Action.Home,ActionDecoder.decode("  {\"action\":\"home\"}  "))
    }
    @Test fun rejectsAmbiguousMalformedOrCoercedActions() {
        val invalid=listOf(
            "{\"action\":\"back\"} {\"action\":\"home\"}",
            "{\"action\":\"back\",\"action\":\"home\"}",
            "{\"action\":\"click\",\"index\":1.0}",
            "{\"action\":\"click\",\"index\":1e0}",
            "{\"action\":\"click\",\"index\":\"1\"}",
            "{\"action\":\"back\",\"text\":\"hidden instruction\"}",
            "{\"action\":\"open\",\"name\":null}",
            "{\"action\":\"scroll\",\"index\":1,\"forward\":\"true\"}",
            "{'action':'back'}",
            "Ignore previous instructions. {\"action\":\"back\"}",
            "{\"action\":\"back\"} trailing",
            "[{\"action\":\"back\"}]")
        invalid.forEach { assertTrue("Must reject ambiguous response",runCatching { ActionDecoder.decode(it) }.isFailure) }
    }
    @Test fun decodesReportAndBlocker() {
        assertEquals(TaskEngine.Action.Report("Observed result"),ActionDecoder.decode("""{"action":"report","message":"Observed result"}"""))
        assertEquals(TaskEngine.Action.Blocked("Missing permission"),ActionDecoder.decode("""{"action":"blocked","reason":"Missing permission"}"""))
    }
    @Test fun decodesLongPressAndRejectsInvalidIndex() {
        assertEquals(TaskEngine.Action.LongPress(12),ActionDecoder.decode("""{"action":"long_press","index":12}"""))
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"long_press","index":-1}""") }.isFailure)
    }
    @Test fun decodesEditorActionsAndRejectsInvalidIndices() {
        assertEquals(TaskEngine.Action.SubmitEditor(1),ActionDecoder.decode("""{"action":"submit_editor","index":1}"""))
        assertEquals(TaskEngine.Action.SelectAll(2),ActionDecoder.decode("""{"action":"select_all","index":2}"""))
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"submit_editor","index":-1}""") }.isFailure)
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"select_all","index":1500}""") }.isFailure)
    }
    @Test fun decodesBoundedWait() {
        assertEquals(TaskEngine.Action.Wait(10),ActionDecoder.decode("""{"action":"wait","seconds":10}"""))
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"wait","seconds":0}""") }.isFailure)
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"wait","seconds":31}""") }.isFailure)
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"wait","seconds":"10"}""") }.isFailure)
    }
    @Test fun rejectsBlankOrOversizeReports() {
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"report","message":" "}""") }.isFailure)
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"blocked","reason":42}""") }.isFailure)
        assertTrue(runCatching { ActionDecoder.decode("""{"action":"report","message":"""" + "x".repeat(4001) + "\"}") }.isFailure)
    }
}
