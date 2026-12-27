package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ai.TryOnServiceRouter
import com.example.data.ai.VirtualTryOnService
import com.example.data.ai.configureAppCheck
import com.example.data.local.AtelierDatabase
import com.example.data.local.ImageStorageManager
import com.example.data.local.SecureApiKeyStore
import com.example.data.local.UserPreferencesDataStore
import com.example.data.local.V2PreferencesDataStore
import com.example.data.network.NetworkMonitor
import com.example.data.repository.AtelierRepository
import com.example.ui.AtelierApp
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.state.AtelierViewModel
import com.example.ui.state.ClosetV2ViewModel
import com.example.ui.theme.AtelierTheme
import com.example.ui.theme.isThemeCurrentlyDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val appContext = applicationContext
        val database = AtelierDatabase.getInstance(appContext)
        val imageStorage = ImageStorageManager(appContext)
        val firebaseAiService = VirtualTryOnService(appContext)
        val repository = AtelierRepository(
            dao = database.atelierDao(),
            preferencesDataStore = UserPreferencesDataStore(appContext),
            imageStorage = imageStorage,
            aiService = firebaseAiService,
            secureApiKeyStore = SecureApiKeyStore(appContext),
            tryOnRouter = TryOnServiceRouter(firebaseAiService)
        )
        val networkMonitor = NetworkMonitor(appContext)
        val viewModel = ViewModelProvider(
            this,
            AtelierViewModel.provideFactory(repository, networkMonitor)
        )[AtelierViewModel::class.java]

        val v2ViewModel = ViewModelProvider(
            this,
            ClosetV2ViewModel.provideFactory(
                dao = database.atelierDao(),
                v2Prefs = V2PreferencesDataStore(appContext),
                imageStorage = imageStorage
            )
        )[ClosetV2ViewModel::class.java]

        setContent {
            val v2Prefs by v2ViewModel.prefs.collectAsStateWithLifecycle()
            val localizedStrings = remember(v2Prefs.language) { stringsFor(v2Prefs.language) }
            val darkBars = isThemeCurrentlyDark(v2Prefs.themeMode)

            // Sync system bar icon contrast with active light/dark theme
            enableEdgeToEdge(
                statusBarStyle = if (darkBars) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                },
                navigationBarStyle = if (darkBars) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            )

            AtelierTheme(
                themeMode = v2Prefs.themeMode,
                amoledBlack = v2Prefs.amoledBlack
            ) {
                CompositionLocalProvider(
                    LocalStrings provides localizedStrings,
                    LocalLayoutDirection provides v2Prefs.language.layoutDirection
                ) {
                    AtelierApp(
                        viewModel = viewModel,
                        v2ViewModel = v2ViewModel
                    )
                }
            }
        }
    }
}
