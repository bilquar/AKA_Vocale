package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.VoiceQaScreen
import com.example.ui.VoiceQaViewModel
import com.example.ui.theme.EchoVocalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EchoVocalTheme {
                val viewModel: VoiceQaViewModel = viewModel(
                    factory = VoiceQaViewModel.Factory(applicationContext)
                )
                VoiceQaScreen(viewModel = viewModel)
            }
        }
    }
}
