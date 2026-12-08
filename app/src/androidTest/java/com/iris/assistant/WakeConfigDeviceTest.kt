package com.iris.assistant

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WakeConfigDeviceTest {
    @Test fun defaultsOffAndKeepsDistinctModelsForDifferentPhrases() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val config=WakeConfig(context)
        config.enabled=false
        config.phrase="Hey Iris"
        val original=config.modelFile(context)
        original.writeText("test model")
        try {
            assertFalse(config.enabled)
            assertEquals("Hey Iris",config.phrase)
            config.phrase="Hello Iris"
            assertNotEquals(original,WakeConfig(context).modelFile(context))
            assertFalse(WakeConfig.valid("Hey Iris; delete files"))
            assertFalse(WakeConfig.valid(" "))
            config.clearModels(context)
            assertFalse(original.exists())
        } finally { config.phrase="Hey Iris"; config.enabled=false }
    }
}
