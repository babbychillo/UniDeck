package com.unideck.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.zIndex
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.notifications.BirthdayNotificationScheduler
import com.unideck.app.ui.UniDeckApp
import com.unideck.app.ui.UniDeckViewModel
import com.unideck.app.ui.components.LaunchLoaderOverlay
import com.unideck.app.ui.theme.UniDeckTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private data class AsyncBootstrapState(
    val isPreferencesLoaded: Boolean = false,
    val isDatabaseReady: Boolean = false,
    val loadedPreferences: UserPreferences? = null
) {
    val isReady: Boolean
        get() = isPreferencesLoaded && isDatabaseReady
}

class MainActivity : ComponentActivity() {

    private val viewModel: UniDeckViewModel by viewModels()
    private val bootstrapState = MutableStateFlow(AsyncBootstrapState())
    private var pendingLaunchIntent: Intent? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val launchStartRealtimeMs = SystemClock.elapsedRealtime()
        // Dismiss the OS SplashScreen immediately on frame 1 so the instant AVD Material You
        // loader hands off seamlessly to Compose's live Material 3 Expressive LoadingIndicator.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.remove()
        }

        // Zero synchronous DataStore, Room, ViewModel, or SharedPreferences reads on the main thread.
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val barStyle = if (systemDark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !systemDark
            isAppearanceLightNavigationBars = !systemDark
        }

        pendingLaunchIntent = intent

        val app = application as UniDeckApplication
        val skipLaunchLoader = savedInstanceState != null && app.isBootstrapComplete

        // Kick off Room & DataStore initialization fully asynchronously on Dispatchers.IO.
        startAsyncDataInitialization(app)

        setContent {
            val asyncBootstrap by bootstrapState.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()

            var loaderFirstFrameDrawn by remember { mutableStateOf(skipLaunchLoader) }
            var minLoaderWindowElapsed by remember { mutableStateOf(skipLaunchLoader) }
            var contentFirstFrameDrawn by remember { mutableStateOf(skipLaunchLoader) }
            var launchTransitionFinished by remember { mutableStateOf(skipLaunchLoader) }

            LaunchedEffect(Unit) {
                if (!skipLaunchLoader) {
                    // Wait until Frame 1 of the Material 3 Expressive LoadingIndicator has rendered
                    withFrameNanos { }
                    loaderFirstFrameDrawn = true
                    // Keep the Material You loader visible for a clean 2-second total launch window
                    // (guaranteeing at least 1.6s of visible Compose animation + wordmark).
                    val elapsedSinceCreateMs = SystemClock.elapsedRealtime() - launchStartRealtimeMs
                    val remainingMs = (LAUNCH_LOADER_DURATION_MS - elapsedSinceCreateMs)
                        .coerceIn(1_600L, LAUNCH_LOADER_DURATION_MS)
                    delay(remainingMs)
                    minLoaderWindowElapsed = true
                }
            }

            // Defer ViewModel & full NavHost composition until Frame 1 of the loader is on screen
            // AND asynchronous Room/DataStore initialization on Dispatchers.IO has completed.
            val shouldMountAppContent = skipLaunchLoader ||
                (loaderFirstFrameDrawn && asyncBootstrap.isReady)

            val activeViewModel: UniDeckViewModel? = if (shouldMountAppContent) viewModel else null
            val livePreferences = if (activeViewModel != null) {
                activeViewModel.preferences.collectAsStateWithLifecycle().value
            } else {
                null
            }
            val vmSplashState = if (activeViewModel != null) {
                activeViewModel.splashState.collectAsStateWithLifecycle().value
            } else {
                null
            }

            // Resolve theme seamlessly: system Material You on Frame 1 -> DataStore prefs as soon as
            // Dispatchers.IO emits -> live ViewModel preferences once mounted.
            val effectivePreferences = when {
                livePreferences != null && vmSplashState?.isThemePreferencesLoaded == true -> livePreferences
                asyncBootstrap.loadedPreferences != null -> asyncBootstrap.loadedPreferences!!
                else -> UserPreferences(
                    themeMode = ThemeMode.SYSTEM,
                    dynamicMonetEnabled = true,
                    pitchBlackEnabled = false
                )
            }

            val resolvedDark = when (effectivePreferences.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemDark
            }

            val isAllStateReady = asyncBootstrap.isReady &&
                (vmSplashState?.isReady == true) &&
                contentFirstFrameDrawn

            val showLaunchLoader = !launchTransitionFinished &&
                !(isAllStateReady && minLoaderWindowElapsed)

            LaunchedEffect(activeViewModel) {
                val vm = activeViewModel ?: return@LaunchedEffect
                pendingLaunchIntent?.let { incoming ->
                    pendingLaunchIntent = null
                    handleIncomingIntent(incoming, vm)
                }
            }

            LaunchedEffect(showLaunchLoader, activeViewModel) {
                if (!showLaunchLoader && !launchTransitionFinished) {
                    delay(300L)
                    launchTransitionFinished = true
                    activeViewModel?.markLaunchTransitionCompleted()
                }
            }

            UniDeckTheme(preferences = effectivePreferences) {
                val bgArgb = MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (activeViewModel != null) {
                            UniDeckApp(
                                viewModel = activeViewModel,
                                onFirstContentFrameRendered = { contentFirstFrameDrawn = true }
                            )
                        }
                        LaunchLoaderOverlay(
                            visible = showLaunchLoader,
                            modifier = Modifier.zIndex(100f)
                        )
                    }
                }
            }
        }
    }

    /**
     * Initializes DataStore preferences and the Room database concurrently on Dispatchers.IO
     * with zero main-thread blocking so Frame 1 renders the Material 3 Expressive loader instantly.
     */
    private fun startAsyncDataInitialization(app: UniDeckApplication) {
        lifecycleScope.launch(Dispatchers.IO) {
            coroutineScope {
                val prefsDeferred = async {
                    val loaded = withTimeoutOrNull(1_500L) {
                        app.preferencesRepository.preferencesFlow.first()
                    }
                    bootstrapState.update {
                        it.copy(
                            isPreferencesLoaded = true,
                            loadedPreferences = loaded ?: it.loadedPreferences
                        )
                    }
                }
                val dbDeferred = async {
                    withTimeoutOrNull(1_500L) {
                        val repo = app.repository
                        repo.ensureInitialSemester()
                        repo.semesters.first { it.isNotEmpty() }
                    }
                    bootstrapState.update { it.copy(isDatabaseReady = true) }
                }
                prefsDeferred.await()
                dbDeferred.await()
            }
            app.isBootstrapComplete = true
            bootstrapState.update {
                it.copy(isPreferencesLoaded = true, isDatabaseReady = true)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (bootstrapState.value.isReady) {
            handleIncomingIntent(intent, viewModel)
        } else {
            pendingLaunchIntent = intent
        }
    }

    private fun handleIncomingIntent(incomingIntent: Intent?, vm: UniDeckViewModel) {
        if (incomingIntent == null) return
        if (incomingIntent.getBooleanExtra(BirthdayNotificationScheduler.EXTRA_OPEN_BIRTHDAY_TODAY, false)) {
            vm.openBirthdayCelebrationFromNotification()
            setIntent(Intent())
            return
        }
        val uri = extractIncomingBackupUri(incomingIntent) ?: return
        vm.handleIncomingBackupUri(uri)
        // Clear the intent immediately so configuration changes (e.g., screen rotation)
        // never re-trigger the import confirmation dialog.
        setIntent(Intent())
    }

    private fun extractIncomingBackupUri(incomingIntent: Intent?): Uri? {
        if (incomingIntent == null) return null
        return when (incomingIntent.action) {
            Intent.ACTION_VIEW -> incomingIntent.data
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(incomingIntent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: incomingIntent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }
    }

    private companion object {
        const val LAUNCH_LOADER_DURATION_MS = 2_000L
    }
}
