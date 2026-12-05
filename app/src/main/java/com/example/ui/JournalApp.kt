package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.Mood
import com.example.ui.navigation.JournalDestination
import com.example.ui.screens.EntriesScreen
import com.example.ui.screens.NewEntryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

@Composable
fun JournalApp(
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  newEntryState: NewEntryUiState,
  onTitleChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onMoodSelected: (Mood) -> Unit,
  onSaveEntry: () -> Boolean,
  modifier: Modifier = Modifier,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current

  val handleSaveClick: () -> Unit = {
    val saved = onSaveEntry()
    val message = if (saved) {
      context.getString(R.string.new_entry_saved_message)
    } else {
      context.getString(R.string.new_entry_empty_error)
    }
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(message)
    }
  }

  val navigateToTab: (JournalDestination) -> Unit = { destination ->
    navController.navigate(destination.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    if (useNavRail) {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            JournalDestination.entries.forEach { destination ->
              val selected = currentDestination?.hierarchy?.any {
                it.route == destination.route
              } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(destination) },
                icon = {
                  Icon(
                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                    contentDescription = stringResource(destination.labelRes),
                  )
                },
                label = { Text(text = stringResource(destination.labelRes)) },
                modifier = Modifier.testTag(destination.testTag),
              )
            }
          }

          JournalNavHost(
            navController = navController,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            newEntryState = newEntryState,
            onTitleChange = onTitleChange,
            onBodyChange = onBodyChange,
            onMoodSelected = onMoodSelected,
            onSaveClick = handleSaveClick,
            onNavigateToNewEntry = { navigateToTab(JournalDestination.NewEntry) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            JournalDestination.entries.forEach { destination ->
              val selected = currentDestination?.hierarchy?.any {
                it.route == destination.route
              } == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(destination) },
                icon = {
                  Icon(
                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                    contentDescription = stringResource(destination.labelRes),
                  )
                },
                label = { Text(text = stringResource(destination.labelRes)) },
                modifier = Modifier.testTag(destination.testTag),
              )
            }
          }
        },
      ) { innerPadding ->
        JournalNavHost(
          navController = navController,
          themeMode = themeMode,
          onThemeModeChange = onThemeModeChange,
          newEntryState = newEntryState,
          onTitleChange = onTitleChange,
          onBodyChange = onBodyChange,
          onMoodSelected = onMoodSelected,
          onSaveClick = handleSaveClick,
          onNavigateToNewEntry = { navigateToTab(JournalDestination.NewEntry) },
          modifier = Modifier.padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun JournalNavHost(
  navController: NavHostController,
  themeMode: ThemeMode,
  onThemeModeChange: (ThemeMode) -> Unit,
  newEntryState: NewEntryUiState,
  onTitleChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onMoodSelected: (Mood) -> Unit,
  onSaveClick: () -> Unit,
  onNavigateToNewEntry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  NavHost(
    navController = navController,
    startDestination = JournalDestination.Entries.route,
    modifier = modifier.fillMaxSize(),
  ) {
    composable(JournalDestination.Entries.route) {
      EntriesScreen(onNavigateToNewEntry = onNavigateToNewEntry)
    }
    composable(JournalDestination.NewEntry.route) {
      NewEntryScreen(
        uiState = newEntryState,
        onTitleChange = onTitleChange,
        onBodyChange = onBodyChange,
        onMoodSelected = onMoodSelected,
        onSaveClick = onSaveClick,
      )
    }
    composable(JournalDestination.Settings.route) {
      SettingsScreen(
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
      )
    }
  }
}
