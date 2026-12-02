package com.e621.net

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.ui.Modifier
import com.e621.net.data.local.AuthDataStore
import com.e621.net.data.local.WatchedTagWorker
import com.e621.net.ui.components.LocalQuickActionPreview
import com.e621.net.ui.components.QuickActionPreviewController
import com.e621.net.ui.components.QuickActionPreviewHost
import com.e621.net.ui.navigation.E6NavHost
import com.e621.net.ui.screen.SetupScreen
import com.e621.net.ui.theme.E6Theme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var authDataStore: AuthDataStore

    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WatchedTagWorker.createChannel(this)

        deepLink = intent?.getStringExtra("navigate_to")

        setContent {
            val darkModePref by authDataStore.darkMode.collectAsState(initial = "system")
            val dynamicColors by authDataStore.dynamicColors.collectAsState(initial = true)
            val reducedMotion by authDataStore.reducedMotion.collectAsState(initial = false)

            var setupDone by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(Unit) {
                setupDone = authDataStore.setupCompleted.first()
            }

            val storagePermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O..Build.VERSION_CODES.P) {
                    if (
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                }
            }

            val darkTheme = when (darkModePref) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            E6Theme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColors,
                reducedMotion = reducedMotion,
            ) {

                val quickActions = remember { QuickActionPreviewController() }
                CompositionLocalProvider(LocalQuickActionPreview provides quickActions) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when (setupDone) {
                            null -> Box(modifier = Modifier.fillMaxSize())

                            false -> SetupScreen(onDone = { setupDone = true })

                            true -> Box(modifier = Modifier.fillMaxSize()) {
                                E6NavHost(
                                    deepLink = deepLink,
                                    onDeepLinkConsumed = {
                                        this@MainActivity.intent?.removeExtra("navigate_to")
                                        deepLink = null
                                    }
                                )
                                QuickActionPreviewHost(controller = quickActions)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        this.intent = intent
        deepLink = intent.getStringExtra("navigate_to")
    }
}
