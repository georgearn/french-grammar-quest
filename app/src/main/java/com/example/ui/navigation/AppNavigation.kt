package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.ui.R as UiR
import com.example.core.designsystem.component.FloatingNavBar
import com.example.core.designsystem.component.NavBarItem
import com.example.core.designsystem.component.glassTopBar
import com.example.feature.explore.ExploreScreen
import com.example.feature.create.CreateScreen
import com.example.core.ui.isEnglish
import com.example.feature.map.MapScreen
import com.example.feature.settings.SettingsScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

object Routes {
  const val EXPLORE = "explore"
  const val CREATE = "create"
  const val MAP = "map"
  const val SETTINGS = "settings"
}

/** Bottom-bar destinations. Each keeps its own state when the user switches tabs. */
enum class TopLevelDestination(
  val route: String,
  @param:StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector
) {
  EXPLORE(Routes.EXPLORE, UiR.string.nav_explore, Icons.Filled.Lightbulb, Icons.Outlined.Lightbulb),
  CREATE(Routes.CREATE, UiR.string.nav_create, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
  MAP(Routes.MAP, UiR.string.nav_map, Icons.Filled.Hub, Icons.Outlined.Hub)
}

/**
 * App root. Screens draw edge to edge into a haze source; the top bar and the floating navigation
 * pill sit on top as glass, and every screen gets the bars' size as content padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrenchGrammarQuestApp(onToggleLanguage: () -> Unit) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val currentTab = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }
  val hazeState = rememberHazeState()

  val navItems = TopLevelDestination.entries.map {
    NavBarItem(it.route, stringResource(it.labelRes), it.selectedIcon, it.unselectedIcon)
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = currentTab?.let { stringResource(it.labelRes) }
              ?: if (currentRoute == Routes.SETTINGS) stringResource(R.string.settings_title) else "",
            style = MaterialTheme.typography.titleLarge
          )
        },
        navigationIcon = {
          if (currentTab == null && currentRoute != null) {
            IconButton(onClick = { navController.popBackStack() }) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
          }
        },
        actions = {
          LanguageToggle(isOn = isEnglish, onToggle = onToggleLanguage)
          if (currentRoute != Routes.SETTINGS) {
            IconButton(onClick = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }) {
              Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = Color.Transparent,
          scrolledContainerColor = Color.Transparent
        ),
        modifier = Modifier.glassTopBar(hazeState)
      )
    },
    bottomBar = {
      if (currentTab != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          FloatingNavBar(
            items = navItems,
            selectedKey = currentTab.route,
            onSelect = { item ->
              TopLevelDestination.entries.firstOrNull { it.route == item.key }?.let(navController::navigateToTab)
            },
            hazeState = hazeState
          )
        }
      }
    },
    // The bars handle their own insets; screens get them through the content padding.
    contentWindowInsets = WindowInsets(0, 0, 0, 0)
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = Routes.EXPLORE,
      modifier = Modifier
        .fillMaxSize()
        .hazeSource(hazeState)
        // Lets screens use imePadding() without double-counting the bars.
        .consumeWindowInsets(innerPadding),
      enterTransition = { fadeIn() },
      exitTransition = { fadeOut() }
    ) {
      composable(Routes.EXPLORE) {
        ExploreScreen(
          contentPadding = innerPadding,
          onNavigateToCreate = { navController.navigateToTab(TopLevelDestination.CREATE) },
          onNavigateToMap = { navController.navigateToTab(TopLevelDestination.MAP) }
        )
      }
      composable(Routes.CREATE) {
        CreateScreen(
          contentPadding = innerPadding,
          onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } }
        )
      }
      composable(Routes.MAP) {
        MapScreen(
          contentPadding = innerPadding,
          onNavigateToExplore = { navController.navigateToTab(TopLevelDestination.EXPLORE) },
          onNavigateToCreate = { navController.navigateToTab(TopLevelDestination.CREATE) }
        )
      }
      composable(Routes.SETTINGS) {
        SettingsScreen(contentPadding = innerPadding)
      }
    }
  }
}

/**
 * Standard bottom-bar navigation: one copy of each tab, tab state saved and restored, and Back
 * from any tab returns to the start tab before leaving the app.
 */
private fun NavHostController.navigateToTab(destination: TopLevelDestination) {
  navigate(destination.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
  }
}

@Composable
private fun LanguageToggle(isOn: Boolean, onToggle: () -> Unit) {
  FilterChip(
    selected = isOn,
    onClick = onToggle,
    label = { Text("EN") },
    leadingIcon = {
      Icon(
        Icons.Filled.Translate,
        contentDescription = stringResource(if (isOn) R.string.language_back_to_french else R.string.language_show_english),
        modifier = Modifier.size(FilterChipDefaults.IconSize)
      )
    },
    modifier = Modifier
      .padding(end = 4.dp)
      .testTag("language_toggle")
  )
}
