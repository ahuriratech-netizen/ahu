package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.TrackDatabase
import com.example.data.TrackRepository
import com.example.ui.MainAppContent
import com.example.ui.SharedMusicViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private lateinit var database: TrackDatabase
  private lateinit var repository: TrackRepository
  private lateinit var viewModel: SharedMusicViewModel

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Room Database & Repository
    database = TrackDatabase.getDatabase(this)
    repository = TrackRepository(database.trackDao())

    // Initialize ViewModel with manual Repository injecting factory
    val factory = object : ViewModelProvider.Factory {
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SharedMusicViewModel::class.java)) {
          @Suppress("UNCHECKED_CAST")
          return SharedMusicViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
      }
    }
    viewModel = ViewModelProvider(this, factory)[SharedMusicViewModel::class.java]

    setContent {
      MyApplicationTheme {
        MainAppContent(
          viewModel = viewModel,
          repository = repository
        )
      }
    }
  }
}

