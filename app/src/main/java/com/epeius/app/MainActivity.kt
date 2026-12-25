package com.epeius.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.epeius.app.ui.EpeiusApp
import com.epeius.app.ui.EpeiusViewModel
import com.epeius.app.ui.theme.EpeiusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: EpeiusViewModel = viewModel(
                factory = EpeiusViewModel.Factory(application)
            )
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            EpeiusTheme(
                themeMode = appearance.themeMode,
                dynamicColor = appearance.dynamicColor
            ) {
                EpeiusApp(viewModel = viewModel)
            }
        }
    }
}
