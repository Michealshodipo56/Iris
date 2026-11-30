package com.iris.assistant

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import android.view.Display
import java.io.ByteArrayOutputStream

/** No persistent image storage. Secure windows remain subject to Android capture restrictions. */
object ScreenCapture {
    fun capture(service: AccessibilityService, expected: ScreenController.Snapshot, result: (String?) -> Unit) {
        if (Build.VERSION.SDK_INT < 30 || ScreenController(service).observe() != expected) {
            result(null); return
        }
        captureSupported(service,expected,result)
    }

    @android.annotation.TargetApi(30)
    private fun captureSupported(service: AccessibilityService, expected: ScreenController.Snapshot, result: (String?) -> Unit) {
        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY,service.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onFailure(errorCode: Int) { result(null) }
                    override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                        val buffer = screenshot.hardwareBuffer
                        val encoded = try {
                            if (ScreenController(service).observe() != expected) null
                            else {
                                val original = Bitmap.wrapHardwareBuffer(buffer,screenshot.colorSpace)
                                if (original == null) null else try {
                                    val ratio = minOf(1f,900f / maxOf(original.width,original.height))
                                    val software = original.copy(Bitmap.Config.ARGB_8888,false) ?: error("Screenshot conversion unavailable")
                                    try {
                                    val scaled = Bitmap.createScaledBitmap(software,
                                        (original.width*ratio).toInt().coerceAtLeast(1),
                                        (original.height*ratio).toInt().coerceAtLeast(1),true)
                                    try {
                                        val out = ByteArrayOutputStream()
                                        if (scaled.compress(Bitmap.CompressFormat.JPEG,75,out) && out.size() <= 512000)
                                            Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP) else null
                                    } finally { if (scaled !== software) scaled.recycle() }
                                    } finally { software.recycle() }
                                } finally { original.recycle() }
                            }
                        } catch (_: Exception) { null } finally { buffer.close() }
                        result(encoded)
                    }
                })
        } catch (_: Exception) { result(null) }
    }
}
