package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.DiagnosticViewModel
import com.example.ui.MainScreen
import com.example.ui.theme.VmDiagnostTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      VmDiagnostTheme(darkTheme = true) {
        val diagnosticViewModel: DiagnosticViewModel = viewModel()
        MainScreen(viewModel = diagnosticViewModel)
      }
    }
  }
}
