package com.unideck.app

import com.unideck.app.ui.SplashScreenState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashScreenStateTest {

    @Test
    fun splashScreenStateReadinessRequiresBothThemeAndData() {
        val initial = SplashScreenState()
        assertFalse(initial.isReady)
        assertFalse(initial.hasCompletedLaunchTransition)

        val onlyTheme = initial.copy(isThemePreferencesLoaded = true)
        assertFalse(onlyTheme.isReady)

        val onlyData = initial.copy(isInitialUiStateLoaded = true)
        assertFalse(onlyData.isReady)

        val ready = onlyTheme.copy(isInitialUiStateLoaded = true)
        assertTrue(ready.isReady)
        assertFalse(ready.hasCompletedLaunchTransition)

        val done = ready.copy(hasCompletedLaunchTransition = true)
        assertTrue(done.isReady)
        assertTrue(done.hasCompletedLaunchTransition)
    }
}
