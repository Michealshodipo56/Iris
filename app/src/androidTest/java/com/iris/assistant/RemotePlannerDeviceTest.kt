package com.iris.assistant

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URL
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.cert.Certificate
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.*

@RunWith(AndroidJUnit4::class)
class RemotePlannerDeviceTest {
    private class Connection(private val payload: String, private val status: Int = 200) :
        HttpsURLConnection(URL("https://example.invalid/v1/chat/completions")) {
        val sent=ByteArrayOutputStream()
        var disconnected=false
        override fun connect() {}
        override fun disconnect() { disconnected=true }
        override fun usingProxy()=false
        override fun getCipherSuite()="TEST_ONLY"
        override fun getLocalCertificates(): Array<Certificate>? = null
        override fun getServerCertificates(): Array<Certificate> = emptyArray()
        override fun getOutputStream()=sent
        override fun getInputStream()=ByteArrayInputStream(payload.toByteArray(Charsets.UTF_8))
        override fun getResponseCode()=status
    }
    private fun response(action: String): String = JSONObject().put("choices",JSONArray()
        .put(JSONObject().put("message",JSONObject().put("content",action)))).toString()
    private fun <T> run(block: suspend () -> T): T {
        var result: Result<T>?=null
        block.startCoroutine(object : Continuation<T> {
            override val context=EmptyCoroutineContext
            override fun resumeWith(value: Result<T>) { result=value }
        })
        return requireNotNull(result).getOrThrow()
    }
    @Test fun serializesRedactedObservationAndExplicitlySelectedAppsOnly() {
        val connection=Connection(response("{\"action\":\"report\",\"message\":\"Visible label observed\"}"))
        val planner=RemotePlanner("https://example.invalid/v1/chat/completions","test-model","synthetic-test-key",
            { listOf(AppLauncher.App("Calculator","example.calculator")) }, { connection })
        val snapshot=ScreenController.Snapshot("example.app",42,listOf(
            ScreenController.Element(0,"TextView","Visible label",false,false,false),
            ScreenController.Element(1,"EditText","private editor value",false,true,false,
                textDigest="private-digest",textLength=20,selectionStart=0,selectionEnd=20)))
        run { planner.next("Read Calculator",snapshot,"Task started") }
        val sent=connection.sent.toString("UTF-8")
        val body=JSONObject(sent)
        val observation=JSONObject(body.getJSONArray("messages").getJSONObject(1).getString("content"))
        assertEquals("",observation.getJSONArray("elements").getJSONObject(1).getString("label"))
        assertFalse(sent.contains("private editor value"))
        assertFalse(sent.contains("private-digest"))
        assertFalse(sent.contains("selectionStart"))
        assertEquals("example.calculator",observation.getJSONArray("matchingApps").getJSONObject(0).getString("package"))
        assertFalse(connection.instanceFollowRedirects)
        assertEquals(15000,connection.connectTimeout)
        assertEquals(30000,connection.readTimeout)
        assertTrue(connection.disconnected)
    }
    @Test fun syntheticProbeNeverQueriesAppInventoryOrScreen() {
        val connection=Connection(response("{\"action\":\"report\",\"message\":\"IRIS_CONNECTION_OK\"}"))
        val planner=RemotePlanner("https://example.invalid/v1/chat/completions","test-model","",
            { error("Probe must not query installed apps") }, { connection })
        assertTrue(run { planner.testConnection() })
        val body=JSONObject(connection.sent.toString("UTF-8"))
        val observation=JSONObject(body.getJSONArray("messages").getJSONObject(1).getString("content"))
        assertEquals(0,observation.getJSONArray("matchingApps").length())
        assertEquals(0,observation.getJSONArray("elements").length())
        assertFalse(observation.getJSONObject("capabilities").getBoolean("screenObserved"))
    }
    @Test fun discoversModelsWithoutSilentlySelectingOne() {
        val connection=Connection("{\"data\":[{\"id\":\"model-b\"},{\"id\":\"model-a\"} ]}")
        var requested: URL?=null
        val planner=RemotePlanner("https://example.invalid/v1/chat/completions","manual-model","test-key",
            connectionFactory={ url -> requested=url; connection })
        assertEquals(listOf("model-a","model-b"),planner.discoverModels())
        assertEquals("https://example.invalid/v1/models",requested.toString())
        assertEquals("GET",connection.requestMethod)
        assertFalse(connection.instanceFollowRedirects)
        assertTrue(connection.disconnected)
        assertEquals(listOf("model-a"),ModelDiscovery.names("{\"data\":[{\"id\":\"model-a\"},{\"id\":\"model-a\"}]}"))
        assertTrue(runCatching { ModelDiscovery.names("x".repeat(65537)) }.isFailure)
    }
    @Test fun rejectsOversizedAndUnauthorizedProviderResponsesWithoutLeakingPayload() {
        val huge=Connection("x".repeat(131073))
        val planner=RemotePlanner("https://example.invalid/v1/chat/completions","test-model","",connectionFactory={ huge })
        assertTrue(runCatching { run { planner.next("Read",null,"Task started") } }.isFailure)
        assertTrue(huge.disconnected)
        val denied=Connection("private provider response",401)
        val rejected=RemotePlanner("https://example.invalid/v1/chat/completions","test-model","",connectionFactory={ denied })
        val error=runCatching { run { rejected.next("Read",null,"Task started") } }.exceptionOrNull()!!
        assertEquals("AI provider rejected authentication or access",PlannerFailure.describe(error))
        assertTrue(denied.disconnected)
    }
}
