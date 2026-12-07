package com.iris.assistant

import android.app.UiAutomation
import android.content.ComponentName
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicReference

/** Real Android accessibility dispatch against a disposable test app, with no model or personal data. */
@RunWith(AndroidJUnit4::class)
class AccessibilityExecutionDeviceTest {
    private val instrumentation=InstrumentationRegistry.getInstrumentation()
    private val target=instrumentation.targetContext
    private val fixture=instrumentation.context.packageName
    private fun <T> main(block: () -> T): T {
        val value=AtomicReference<Result<T>>()
        instrumentation.runOnMainSync { value.set(runCatching(block)) }
        return value.get().getOrThrow()
    }
    private fun waitFor(description: String, predicate: () -> Boolean) {
        val deadline=SystemClock.elapsedRealtime()+30000L
        while (SystemClock.elapsedRealtime() < deadline) {
            if (predicate()) return
            Thread.sleep(100)
        }
        fail("Timed out: " + description)
    }
    private fun shell(ui: UiAutomation, command: String): String =
        ui.executeShellCommand(command).use { fd ->
            FileInputStream(fd.fileDescriptor).bufferedReader().use { it.readText().trim() }
        }
    private fun restore(ui: UiAutomation, key: String, value: String) {
        require(value == "null" || value.matches(Regex("[A-Za-z0-9_./:]+")))
        shell(ui,if(value == "null") "settings delete secure $key" else "settings put secure $key '$value'")
    }
    private fun screenshot(ui: UiAutomation, name: String) {
        require(name.matches(Regex("[a-z-]+")))
        shell(ui,"mkdir -p /data/local/tmp/iris-ui-previews")
        shell(ui,"screencap -p /data/local/tmp/iris-ui-previews/$name.png")
        assertTrue(shell(ui,"stat -c %s /data/local/tmp/iris-ui-previews/$name.png").toLong() > 0)
    }

    @Ignore("The CI instrumentation harness unbinds accessibility services; run this acceptance test with a runner that preserves the service")
    @Test fun realOverlayAndApprovedControlsAcrossApplications() {
        // Shell-only automation does not occupy the accessibility subsystem while Iris binds.
        val ui=instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES or
            UiAutomation.FLAG_DONT_USE_ACCESSIBILITY)
        val oldServices=shell(ui,"settings get secure enabled_accessibility_services")
        val oldEnabled=shell(ui,"settings get secure accessibility_enabled")
        val bell=CompanionPreferences(target)
        val oldBell=bell.bellEnabled
        val component=ComponentName(target,IrisService::class.java).flattenToString()
        try {
            bell.bellEnabled=false
            // Android 13 restricts accessibility for sideloaded APKs. Grant this only in the disposable emulator test.
            val restricted=shell(ui,"appops set ${target.packageName} ACCESS_RESTRICTED_SETTINGS allow")
            assertFalse("Cannot allow emulator test accessibility: $restricted",restricted.contains("Error",true))
            val previous=if(oldServices == "null") emptyList() else oldServices.split(':').filter { it.isNotBlank() }
            val services=previous.filterNot { it == component } + component
            require(services.all { it.matches(Regex("[A-Za-z0-9_./]+")) })
            val needsRebind=main { IrisService.instance == null }
            if (needsRebind) {
                shell(ui,"settings put secure enabled_accessibility_services ''")
                shell(ui,"settings put secure accessibility_enabled 0")
                shell(ui,"settings put secure accessibility_enabled 1")
            }
            if (previous != services || needsRebind)
                shell(ui,"settings put secure enabled_accessibility_services '"+services.joinToString(":")+"'")
            shell(ui,"settings put secure accessibility_enabled 1")
            try { waitFor("Iris accessibility service") { main { IrisService.instance != null } } }
            catch (error: AssertionError) {
                fail("${error.message}; enabled=${shell(ui,"settings get secure enabled_accessibility_services")}; " +
                    "appop=${shell(ui,"appops get ${target.packageName} ACCESS_RESTRICTED_SETTINGS")}; " +
                    "accessibility=${shell(ui,"dumpsys accessibility | tail -n 30").take(2500)}")
            }
            val service=main { IrisService.instance!! }
            val controller=ScreenController(service)
            val launcher=AppLauncher(target)
            val launch=Intent().setComponent(ComponentName(fixture,"com.iris.assistant.fixtures.ControlFixtureActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            target.startActivity(launch)
            waitFor("fixture observation") { main { controller.observe()?.let { it.packageName == fixture &&
                it.elements.any { e -> e.label == "Iris fixture ready" } } == true } }
            val windowUi=instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
            waitFor("companion overlay") { windowUi.windows.any { it.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY } }
            screenshot(ui,"companion-over-fixture")
            val engine=TaskEngine(controller,launcher)
            main { engine.start("Change fixture status, enter sample text, open Settings and return") }
            val before=main { controller.observe()!! }
            val button=before.elements.single { it.label == "Change fixture status" }
            main { assertEquals(TaskEngine.State.AWAITING_CONFIRMATION,engine.propose(TaskEngine.Action.Click(button.index),before)) }
            assertTrue(main { controller.observe()!!.elements.any { it.label == "Iris fixture ready" } })
            main { assertEquals(TaskEngine.State.VERIFYING,engine.approve()) }
            waitFor("approved click outcome") { main { controller.observe()?.elements?.any { it.label == "Iris fixture changed" } == true } }
            main {
                assertFalse("Old snapshot must not dispatch twice",controller.click(before,button.index))
                engine.verified(true)
            }
            val typing=main { controller.observe()!! }
            val editor=typing.elements.single { it.editable }
            val action=TaskEngine.Action.Type(editor.index,"iris-test")
            main {
                engine.propose(action,typing)
                assertEquals(TaskEngine.State.VERIFYING,engine.approve())
            }
            waitFor("verified real text entry") { main {
                ActionVerifier.verify(action,typing,controller.observe()) == ActionVerifier.Result.VERIFIED
            } }
            main { engine.verified(true) }
            for (pkg in listOf("com.android.settings",fixture)) {
                main {
                    engine.propose(TaskEngine.Action.Open(pkg),controller.observe())
                    assertEquals(TaskEngine.State.VERIFYING,engine.approve())
                }
                waitFor("foreground package " + pkg) { main { controller.observe()?.packageName == pkg } }
                main { engine.verified(true) }
            }
            val finish=main { controller.observe()!! }
            main {
                engine.propose(TaskEngine.Action.Finish,finish)
                assertEquals(TaskEngine.State.COMPLETED,engine.approve())
            }
            screenshot(ui,"verified-fixture-result")
            val robot=windowUi.windows.filter { it.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }
                .mapNotNull { it.root }.flatMap { root ->
                    val nodes=mutableListOf<AccessibilityNodeInfo>()
                    fun collect(node: AccessibilityNodeInfo) {
                        nodes.add(node)
                        for(i in 0 until node.childCount) node.getChild(i)?.let { collect(it) }
                    }
                    collect(root); nodes
                }.firstOrNull { it.contentDescription?.contains("Open commands",true) == true }
            assertNotNull("Robot is an accessible command control",robot)
            assertTrue(robot!!.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            waitFor("expanded command panel") { windowUi.windows.mapNotNull { it.root }.any {
                it.findAccessibilityNodeInfosByText("What can I do for you?").isNotEmpty()
            } }
            screenshot(ui,"expanded-command-panel")
        } finally {
            main { IrisService.instance?.cancelAll() }
            restore(ui,"enabled_accessibility_services",oldServices)
            restore(ui,"accessibility_enabled",oldEnabled)
            bell.bellEnabled=oldBell
        }
    }
}
