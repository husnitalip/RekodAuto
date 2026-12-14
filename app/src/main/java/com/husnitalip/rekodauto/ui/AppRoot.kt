package com.husnitalip.rekodauto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.husnitalip.rekodauto.ads.BannerAd
import com.husnitalip.rekodauto.ui.history.HistoryScreen
import com.husnitalip.rekodauto.ui.home.HomeScreen
import com.husnitalip.rekodauto.ui.insights.InsightsScreen
import com.husnitalip.rekodauto.ui.pro.PaywallScreen
import com.husnitalip.rekodauto.ui.record.RecordDetailScreen
import com.husnitalip.rekodauto.ui.record.RecordEditScreen
import com.husnitalip.rekodauto.ui.reminders.RemindersScreen
import com.husnitalip.rekodauto.ui.settings.SettingsScreen
import com.husnitalip.rekodauto.ui.vehicles.VehicleEditScreen
import com.husnitalip.rekodauto.ui.vehicles.VehiclesScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Rounded.Home),
    Tab("history", "History", Icons.AutoMirrored.Rounded.ReceiptLong),
    Tab("reminders", "Reminders", Icons.Rounded.NotificationsActive),
    Tab("insights", "Insights", Icons.Rounded.Insights),
    Tab("settings", "Settings", Icons.Rounded.Settings),
)

object Routes {
    fun recordEdit(id: Long = -1, category: String? = null) =
        "record/edit?id=$id" + (category?.let { "&category=$it" } ?: "")
    fun record(id: Long) = "record/$id"
    fun vehicleEdit(id: Long = -1) = "vehicle/edit?id=$id"
    const val VEHICLES = "vehicles"
    const val PAYWALL = "paywall"
}

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTop = tabs.any { it.route == route }
    val snackbar = remember { SnackbarHostState() }
    val billing = LocalMonetization.current.billing
    val msg by billing.message.collectAsStateWithLifecycle()
    LaunchedEffect(msg) { msg?.let { snackbar.showSnackbar(it); billing.consumeMessage() } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isTop) Column {
                BannerAd()
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, t.label) },
                            label = { Text(t.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
            composable("home") {
                HomeScreen(
                    onAddRecord = { nav.navigate(Routes.recordEdit()) },
                    onOpenRecord = { nav.navigate(Routes.record(it)) },
                    onAddVehicle = { nav.navigate(Routes.vehicleEdit()) },
                    onManageVehicles = { nav.navigate(Routes.VEHICLES) },
                    onOpenReminders = { nav.navigate("reminders") },
                    onSeeAll = { nav.navigate("history") },
                    onPaywall = { nav.navigate(Routes.PAYWALL) },
                )
            }
            composable("history") {
                HistoryScreen(
                    onOpenRecord = { nav.navigate(Routes.record(it)) },
                    onAddRecord = { nav.navigate(Routes.recordEdit()) },
                )
            }
            composable("reminders") {
                RemindersScreen(onLogService = { cat -> nav.navigate(Routes.recordEdit(category = cat)) })
            }
            composable("insights") { InsightsScreen(onPaywall = { nav.navigate(Routes.PAYWALL) }) }
            composable("settings") {
                SettingsScreen(
                    onPaywall = { nav.navigate(Routes.PAYWALL) },
                    onManageVehicles = { nav.navigate(Routes.VEHICLES) },
                )
            }
            composable(
                "record/edit?id={id}&category={category}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("category") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) {
                RecordEditScreen(onDone = { nav.popBackStack() }, onPaywall = { nav.navigate(Routes.PAYWALL) })
            }
            composable("record/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                RecordDetailScreen(
                    onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate(Routes.recordEdit(id)) },
                )
            }
            composable(Routes.VEHICLES) {
                VehiclesScreen(
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate(Routes.vehicleEdit(it)) },
                    onPaywall = { nav.navigate(Routes.PAYWALL) },
                )
            }
            composable(
                "vehicle/edit?id={id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L }),
            ) { VehicleEditScreen(onDone = { nav.popBackStack() }) }
            composable(Routes.PAYWALL) { PaywallScreen(onClose = { nav.popBackStack() }) }
        }
    }
}
