package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.SecurityHelper
import com.example.ui.navigation.TarazinoMainScaffold
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.state.TarazinoViewModel
import com.example.ui.theme.TarazinoTheme

class MainActivity : FragmentActivity() {

    private lateinit var viewModel: TarazinoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as TarazinoApp
        val factory = TarazinoViewModel.Factory(
            repository = app.container.repository,
            preferencesManager = app.container.preferencesManager,
            advisorProvider = app.container.advisorProvider
        )
        viewModel = ViewModelProvider(this, factory)[TarazinoViewModel::class.java]

        setContent {
            val data by viewModel.uiData.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

            TarazinoTheme(themeMode = data.prefs.themeMode) {
                when {
                    !data.isReady -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    !data.prefs.hasCompletedOnboarding -> {
                        WelcomeScreen(
                            onStart = { name, demo ->
                                viewModel.completeOnboarding(name, demo)
                            }
                        )
                    }
                    data.prefs.isPinEnabled && !isUnlocked -> {
                        PinLockScreen(
                            biometricEnabled = data.prefs.biometricEnabled,
                            onVerifyPin = viewModel::verifyPin,
                            onRequestBiometric = {
                                SecurityHelper.showBiometricPrompt(
                                    activity = this@MainActivity,
                                    onSuccess = { viewModel.unlockApp() },
                                    onError = { msg -> viewModel.postToast(msg) }
                                )
                            }
                        )
                    }
                    else -> {
                        TarazinoMainScaffold(data = data, viewModel = viewModel)
                    }
                }
            }
        }
    }
}
