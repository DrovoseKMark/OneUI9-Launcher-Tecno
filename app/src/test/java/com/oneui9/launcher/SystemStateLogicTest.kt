package com.oneui9.launcher

import com.oneui9.launcher.data.SystemStateHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemStateLogicTest {

    @Test
    fun brightnessToSystemInt_clampsSafely() {
        assertEquals(5, SystemStateHelper.brightnessToSystemInt(0f))
        assertEquals(5, SystemStateHelper.brightnessToSystemInt(-1f))
        assertEquals(255, SystemStateHelper.brightnessToSystemInt(1f))
        assertEquals(255, SystemStateHelper.brightnessToSystemInt(1.5f))
        val mid = SystemStateHelper.brightnessToSystemInt(0.5f)
        assertTrue("Expected ~127, got $mid", mid in 125..130)
    }

    @Test
    fun systemIntToBrightness_clampsSafely() {
        assertEquals(0.02f, SystemStateHelper.systemIntToBrightness(0), 0.001f)
        assertEquals(1.0f, SystemStateHelper.systemIntToBrightness(255), 0.001f)
        assertEquals(1.0f, SystemStateHelper.systemIntToBrightness(999), 0.001f)
        val mid = SystemStateHelper.systemIntToBrightness(128)
        assertTrue("Expected ~0.5, got $mid", mid in 0.49f..0.52f)
    }
}
