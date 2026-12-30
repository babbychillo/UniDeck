package com.unideck.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.ui.UniDeckApp
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.theme.UniDeckTheme
import com.unideck.app.widget.core.EXTRA_WIDGET_COURSE_ID
import com.unideck.app.widget.core.EXTRA_WIDGET_DESTINATION
import com.unideck.app.widget.core.WidgetDestination
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class MinimalBootState(
    val isLoaded: Boolean = false,
    val initialPreferences: UserPreferences = UserPreferences()
)

class MainActivity : ComponentActivity() {

    private val viewModel: UniDeckViewModel by viewModels()
    private val bootState = MutableStateFlow(MinimalBootState())
    private var pendingLaunchIntent: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Hold the OS splash strictly while the minimal async DataStore read runs (<50ms typical,
        // capped at 300ms) so the destination screen mounts immediately with zero artificial delay
        // and zero intermediate splash/logo screen.
        splashScreen.setKeepOnScreenCondition { !bootState.value.isLoaded }
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.remove()
        }

        // Zero synchronous Room, DataStore, or WorkManager calls on the main thread.
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val barStyle = if (systemDark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        window.setBackgroundDrawable(
            ColorDrawable(if (systemDark) 0xFF101218.toInt() else 0xFFFAF9FD.toInt())
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !systemDark
            isAppearanceLightNavigationBars = !systemDark
        }

        pendingLaunchIntent = if (isRecentsReplayIntent(intent.flags)) null else intent

        val app = application as UniDeckApplication
        loadMinimalStartupPreferencesAsync(app)

        setContent {
            val boot by bootState.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()

            val livePreferences by viewModel.preferences.collectAsStateWithLifecycle()
            val vmSplashState by viewModel.splashState.collectAsStateWithLifecycle()

            val effectivePreferences = if (vmSplashState.isThemePreferencesLoaded) {
                livePreferences
            } else {
                boot.initialPreferences
            }

            val resolvedDark = when (effectivePreferences.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemDark
            }

            LaunchedEffect(boot.isLoaded) {
                if (boot.isLoaded) {
                    pendingLaunchIntent?.let { incoming ->
                        pendingLaunchIntent = null
                        handleIncomingIntent(incoming, viewModel)
                    }
                }
            }

            UniDeckTheme(preferences = effectivePreferences) {
                val bgArgb = MaterialTheme.colorScheme.background.toArgb()
                LaunchedEffect(bgArgb, resolvedDark) {
                    window.setBackgroundDrawable(ColorDrawable(bgArgb))
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !resolvedDark
                        isAppearanceLightNavigationBars = !resolvedDark
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (boot.isLoaded) {
                        UniDeckApp(
                            viewModel = viewModel,
                            initialPreferences = effectivePreferences
                        )
                    }
                }
            }
        }
    }

    /**
     * Reads only the minimal startup preferences (onboarding-completed flag and theme)
     * asynchronously on Dispatchers.IO with zero main-thread blocking and zero artificial delay.
     */
    private fun loadMinimalStartupPreferencesAsync(app: UniDeckApplication) {
        lifecycleScope.launch(Dispatchers.IO) {
            val cached = runCatching { app.preferencesRepository.getStartupPreferencesSync() }
                .getOrDefault(UserPreferences())
            val loaded = withTimeoutOrNull(450L) {
                app.preferencesRepository.preferencesFlow.first()
            } ?: cached
            app.isBootstrapComplete = true
            bootState.value = MinimalBootState(
                isLoaded = true,
                initialPreferences = loaded
            )
        }
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (bootState.value.isLoaded) {
            handleIncomingIntent(intent, viewModel)
        } else {
            pendingLaunchIntent = if (isRecentsReplayIntent(intent.flags)) null else intent
        }
    }

    private fun handleIncomingIntent(incomingIntent: Intent?, vm: UniDeckViewModel) {
        if (incomingIntent == null) return
        // Ignore replayed launch intents when returning from Android Recents.
        if (isRecentsReplayIntent(incomingIntent.flags)) {
            setIntent(Intent(Intent.ACTION_MAIN))
            return
        }
        val shortcutAction = incomingIntent.getStringExtra("EXTRA_SHORTCUT_ACTION")
        val widgetCourseId = incomingIntent.getLongExtra(EXTRA_WIDGET_COURSE_ID, -1L)
        if (widgetCourseId > 0L) {
            vm.navigateToSubjectFromWidget(widgetCourseId)
            setIntent(Intent(Intent.ACTION_MAIN))
            return
        }
        val widgetDest = WidgetDestination.fromKey(incomingIntent.getStringExtra(EXTRA_WIDGET_DESTINATION))
            ?: if (shortcutAction.equals("ADD_EXTRA_CLASS", ignoreCase = true)) {
                WidgetDestination.ADD_EXTRA_CLASS
            } else {
                null
            }
        if (widgetDest != null) {
            vm.navigateFromWidget(widgetDest)
            setIntent(Intent(Intent.ACTION_MAIN))
            return
        }
        val uri = extractIncomingBackupUri(incomingIntent) ?: return
        vm.handleIncomingBackupUri(uri)
        setIntent(Intent(Intent.ACTION_MAIN))
    }

    internal companion object {
        internal fun isRecentsReplayIntent(flags: Int): Boolean =
            (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0

        internal fun extractIncomingBackupUri(incomingIntent: Intent?): Uri? {
            if (incomingIntent == null) return null
            val firstClipUri = incomingIntent.clipData?.let { clip ->
                (0 until clip.itemCount)
                    .asSequence()
                    .mapNotNull { index -> clip.getItemAt(index)?.uri }
                    .firstOrNull()
            }
            return when (incomingIntent.action) {
                Intent.ACTION_VIEW -> incomingIntent.data ?: firstClipUri
                Intent.ACTION_SEND -> {
                    IntentCompat.getParcelableExtra(incomingIntent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?: firstClipUri
                        ?: incomingIntent.data
                }
                else -> null
            }
        }
    }
}
