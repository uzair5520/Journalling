package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class JournalDestination(
  val route: String,
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  Entries(
    route = "entries",
    labelRes = R.string.nav_entries,
    selectedIcon = Icons.Filled.Book,
    unselectedIcon = Icons.Outlined.Book,
    testTag = "nav_entries",
  ),
  NewEntry(
    route = "new_entry",
    labelRes = R.string.nav_new_entry,
    selectedIcon = Icons.Filled.EditNote,
    unselectedIcon = Icons.Outlined.EditNote,
    testTag = "nav_new_entry",
  ),
  Trades(
    route = "trades",
    labelRes = R.string.nav_trades,
    selectedIcon = Icons.Filled.CandlestickChart,
    unselectedIcon = Icons.Outlined.CandlestickChart,
    testTag = "nav_trades",
  ),
  Review(
    route = "review",
    labelRes = R.string.nav_review,
    selectedIcon = Icons.Filled.Insights,
    unselectedIcon = Icons.Outlined.Insights,
    testTag = "nav_review",
  ),
  Settings(
    route = "settings",
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Filled.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_settings",
  ),
}
