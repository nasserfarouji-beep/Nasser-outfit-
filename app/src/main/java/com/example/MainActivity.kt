package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.ai.TryOnServiceRouter
import com.example.data.ai.VirtualTryOnService
import com.example.data.ai.configureAppCheck
import com.example.data.local.AtelierDatabase
import com.example.data.local.ImageStorageManager
import com.example.data.local.SecureApiKeyStore
import com.example.data.local.UserPreferencesDataStore
import com.example.data.network.NetworkMonitor
import com.example.data.repository.AtelierRepository
import com.example.ui.AtelierApp
import com.example.ui.state.AtelierViewModel
import com.example.ui.theme.AtelierTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val appContext = applicationContext
        val database = AtelierDatabase.getInstance(appContext)
        val firebaseAiService = VirtualTryOnService(appContext)
        val repository = AtelierRepository(
            dao = database.atelierDao(),
            preferencesDataStore = UserPreferencesDataStore(appContext),
            imageStorage = ImageStorageManager(appContext),
            aiService = firebaseAiService,
            secureApiKeyStore = SecureApiKeyStore(appContext),
            tryOnRouter = TryOnServiceRouter(firebaseAiService)
        )
        val networkMonitor = NetworkMonitor(appContext)
        val viewModel = ViewModelProvider(
            this,
            AtelierViewModel.provideFactory(repository, networkMonitor)
        )[AtelierViewModel::class.java]

        setContent {
            AtelierTheme {
                AtelierApp(viewModel = viewModel)
            }
        }
    }
}
