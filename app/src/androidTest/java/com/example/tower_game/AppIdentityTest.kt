package com.example.tower_game

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

@RunWith(AndroidJUnit4::class)
class AppIdentityTest {
    @Test
    fun applicationKeepsItsPackageAndTitle() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.tower_game", appContext.packageName)
        assertEquals("Стражи эпох", appContext.getString(R.string.app_name))
    }
}
