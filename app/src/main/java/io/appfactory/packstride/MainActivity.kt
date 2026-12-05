package io.appfactory.packstride

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.platform.AppLocaleManager
import io.appfactory.packstride.ui.ACTION_NEW_TRIP
import io.appfactory.packstride.ui.ACTION_QUICK_ADD_GEAR
import io.appfactory.packstride.ui.AppRoot
import io.appfactory.packstride.ui.AppRootViewModel
import io.appfactory.packstride.ui.theme.PackStrideTheme

class MainActivity : ComponentActivity() {
    private var launchAction by mutableStateOf<String?>(null)
    private var sharedText by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState != null) {
            launchAction = savedInstanceState.getString(KEY_PENDING_LAUNCH_ACTION)
            sharedText = savedInstanceState.getString(KEY_PENDING_SHARED_TEXT)
        } else {
            consumeIntent(intent)
        }
        val container = AppContainer.from(applicationContext)

        setContent {
            val shellVm: AppRootViewModel = viewModel(factory = AppRootViewModel.factory(container))
            val shellState by shellVm.shellState.collectAsStateWithLifecycle()
            val darkTheme =
                when (shellState.preferences.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }
            PackStrideTheme(
                darkTheme = darkTheme,
                dynamicColor = shellState.preferences.useDynamicColor,
            ) {
                AppRoot(
                    launchAction = launchAction,
                    incomingSharedText = sharedText,
                    onConsumeLaunchAction = {
                        launchAction = null
                        intent?.action = null
                    },
                    onConsumeSharedText = {
                        sharedText = null
                        intent?.removeExtra(Intent.EXTRA_TEXT)
                        if (intent?.action == Intent.ACTION_SEND) {
                            intent?.action = null
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        launchAction?.let { outState.putString(KEY_PENDING_LAUNCH_ACTION, it) }
        sharedText?.take(MAX_SAVED_SHARED_TEXT_CHARS)?.let {
            outState.putString(KEY_PENDING_SHARED_TEXT, it)
        }
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val incoming = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!incoming.isNullOrBlank()) {
                sharedText = incoming.take(MAX_SHARED_TEXT_CHARS)
            }
            intent.removeExtra(Intent.EXTRA_TEXT)
            intent.action = null
        } else if (intent.action == ACTION_NEW_TRIP || intent.action == ACTION_QUICK_ADD_GEAR) {
            launchAction = intent.action
            intent.action = null
        }
    }

    private companion object {
        const val KEY_PENDING_LAUNCH_ACTION = "pending_launch_action"
        const val KEY_PENDING_SHARED_TEXT = "pending_shared_text"
        const val MAX_SHARED_TEXT_CHARS = 1_000_000
        const val MAX_SAVED_SHARED_TEXT_CHARS = 128_000
    }
}
