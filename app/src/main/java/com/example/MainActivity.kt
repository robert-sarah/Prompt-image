package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.PromptRepository
import com.example.ui.MainScreen
import com.example.ui.PromptViewModel
import com.example.ui.PromptViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Database, Repository and ViewModel
    val database = AppDatabase.getDatabase(this)
    val repository = PromptRepository(database.promptDao())
    val viewModel = ViewModelProvider(this, PromptViewModelFactory(repository))[PromptViewModel::class.java]

    setContent {
      MyApplicationTheme(darkTheme = false, dynamicColor = false) {
        MainScreen(viewModel = viewModel)
      }
    }
  }
}

