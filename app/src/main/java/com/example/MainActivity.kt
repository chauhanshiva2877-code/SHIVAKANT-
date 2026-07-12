package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import com.example.ui.AttendanceViewModel
import com.example.ui.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val viewModel = ViewModelProvider(
      this,
      AttendanceViewModel.Factory(application)
    )[AttendanceViewModel::class.java]

    setContent {
      val userProfile by viewModel.userProfile.collectAsState()
      MyApplicationTheme(darkTheme = userProfile.useDarkMode, dynamicColor = false) {
        MainScreen(viewModel = viewModel)
      }
    }
  }
}
