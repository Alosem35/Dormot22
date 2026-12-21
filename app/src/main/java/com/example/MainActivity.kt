package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.data.StudyPreferencesRepository
import com.example.ui.DermStudyScreen
import com.example.ui.DermStudyViewModel
import com.example.ui.theme.DermNotesTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: DermStudyViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = StudyPreferencesRepository(applicationContext)
        viewModel = ViewModelProvider(
            this,
            DermStudyViewModel.provideFactory(repository)
        )[DermStudyViewModel::class.java]

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDarkLightboxOpen = uiState.selectedAtlasPhoto != null || uiState.isLightboxOpen
            val isAtlasHeaderHidden = uiState.activeTab == AppTab.ATLAS && uiState.isAtlasChromeEffectivelyHidden
            val forceDarkStatusBar = isDarkLightboxOpen ||
                (uiState.activeTab != AppTab.NOTES &&
                    !isAtlasHeaderHidden &&
                    uiState.spotterSession == null &&
                    uiState.activeQuizSession == null)
            DermNotesTheme(
                readingTheme = uiState.preferences.theme,
                forceDarkStatusBar = forceDarkStatusBar,
                forceDarkNavBar = isDarkLightboxOpen
            ) {
                DermStudyScreen(viewModel = viewModel)
            }
        }
    }
}
