package com.ex0skeleton.remwiz

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.ex0skeleton.remwiz.ui.main.MainScreenViewModel
import com.ex0skeleton.remwiz.ui.main.RemWizRootScreen
import com.ex0skeleton.remwiz.ui.theme.ObsidianBlack
import com.ex0skeleton.remwiz.ui.theme.RemWizTheme

class MainActivity : ComponentActivity() {

  private val viewModel: MainScreenViewModel by viewModels {
    MainScreenViewModel.Factory((application as RemWizApp).container)
  }

  private val notifPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) {}

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
      ) {
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

    setContent {
      RemWizTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = ObsidianBlack,
        ) {
          RemWizRootScreen(viewModel = viewModel)
        }
      }
    }
  }
}
