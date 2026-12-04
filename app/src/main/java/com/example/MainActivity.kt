package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.SpreadsheetAiRepository
import com.example.data.ai.configureAppCheck
import com.example.data.local.GridmindDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WorkbookRepository
import com.example.i18n.LocalizationProvider
import com.example.ui.screens.AppShell
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.GridmindTheme
import com.example.ui.viewmodel.GridmindViewModel
import com.example.ui.viewmodel.NetworkMonitor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            GridmindTheme {
                GridmindRoot()
            }
        }
    }
}

@Composable
private fun GridmindRoot() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    val prefsRepo = remember(context) { UserPreferencesRepository(context) }
    val prefs by prefsRepo.preferences.collectAsState(initial = UserPreferences())
    val strings = remember(prefs.language) { LocalizationProvider.stringsFor(prefs.language) }

    val aiRepo = remember { SpreadsheetAiRepository() }
    val networkMonitor = remember(context) { NetworkMonitor(context) }
    val database = remember(context) { GridmindDatabase.getInstance(context) }
    val workbookRepo = remember(database) {
        WorkbookRepository(database.workbookDao(), ownerUid = "offline_local")
    }

    var hasPlayedSplash by rememberSaveable { mutableStateOf(false) }

    if (!hasPlayedSplash) {
        SplashScreen(
            tagline = strings.tagline,
            reducedMotion = prefs.reducedMotion,
            onFinished = { hasPlayedSplash = true }
        )
        return
    }

    if (!prefs.onboardingCompleted) {
        WelcomeAuthScreen(
            strings = strings,
            currentLanguage = prefs.language,
            onSelectLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
            onEnterWorkspace = {
                scope.launch { prefsRepo.setOnboardingCompleted(true) }
            }
        )
        return
    }

    val viewModel: GridmindViewModel = viewModel(
        factory = GridmindViewModel.Factory(
            workbookRepo = workbookRepo,
            prefsRepo = prefsRepo,
            aiRepo = aiRepo,
            networkMonitor = networkMonitor
        )
    )

    AppShell(viewModel = viewModel)
}
