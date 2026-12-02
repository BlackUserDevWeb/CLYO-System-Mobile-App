package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.ClyoApp
import com.example.ui.theme.ClyoTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val appContainer = (application as ClyoApplication).container
    setContent {
      ClyoTheme {
        ClyoApp(appContainer = appContainer)
      }
    }
  }
}
