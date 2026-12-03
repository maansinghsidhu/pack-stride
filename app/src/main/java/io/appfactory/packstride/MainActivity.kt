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
        consumeIntent(intent)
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
                    onConsumeLaunchAction = { launchAction = null },
                    onConsumeSharedText = { sharedText = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            launchAction = intent.action
        }
    }
}
