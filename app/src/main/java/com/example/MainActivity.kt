package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CartelaDatabaseLoader
import com.example.data.local.BingoDatabase
import com.example.data.local.BingoRepository
import com.example.ui.BingoViewModel
import com.example.ui.ZemenBingoScreen
import com.example.ui.components.LocationGeofenceGate
import com.example.ui.components.SplashIntroScreen
import com.example.ui.theme.ZemenBingoTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    val database = BingoDatabase.getInstance(applicationContext)
    val repository = BingoRepository(database.gameStateDao())
    val cartelaCatalog = CartelaDatabaseLoader.loadBundledCatalog(applicationContext)

    setContent {
      val vm: BingoViewModel = viewModel(
        factory = BingoViewModel.factory(repository, cartelaCatalog),
      )
      val uiState by vm.uiState.collectAsStateWithLifecycle()
      var showSplash by rememberSaveable { mutableStateOf(true) }

      LaunchedEffect(uiState.isDarkMode, showSplash) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
          navigationBarStyle = if (uiState.isDarkMode || showSplash) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          },
        )
      }

      ZemenBingoTheme(darkTheme = uiState.isDarkMode) {
        Box(modifier = Modifier.fillMaxSize()) {
          if (!showSplash) {
            LocationGeofenceGate {
              ZemenBingoScreen(viewModel = vm)
            }
          }
          AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(350)),
          ) {
            SplashIntroScreen(onFinished = { showSplash = false })
          }
        }
      }
    }
  }
}
