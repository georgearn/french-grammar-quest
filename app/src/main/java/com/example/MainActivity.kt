package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.core.ui.ProvideAppLanguage
import com.example.ui.navigation.FrenchGrammarQuestApp
import com.example.core.designsystem.theme.FrenchGrammarTheme
import com.example.core.designsystem.theme.isDark

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val appearance by viewModel.appearance.collectAsStateWithLifecycle()
      val language by viewModel.language.collectAsStateWithLifecycle()
      val darkTheme = appearance.themeMode.isDark()

      // Status/navigation bar icons follow the app theme (not only the system one), so the clock
      // and icons stay readable when the user forces Light or Dark.
      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
          navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        )
        // Content scrolls under the floating bar and the gesture handle: no system scrim on top.
        window.isNavigationBarContrastEnforced = false
        onDispose {}
      }

      FrenchGrammarTheme(appearance = appearance) {
        ProvideAppLanguage(language) {
          FrenchGrammarQuestApp(onToggleLanguage = viewModel::toggleLanguage)
        }
      }
    }
  }
}
