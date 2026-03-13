package com.mitch.template.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.mitch.template.data.CallManager
import com.mitch.template.di.AppContainer
import com.mitch.template.ui.screens.call.CallScreen
import com.mitch.template.ui.screens.call.CallViewModel
import com.mitch.template.ui.screens.analytics.AnalyticsScreen
import com.mitch.template.ui.screens.analytics.AnalyticsViewModel
import com.mitch.template.ui.screens.contacts.ContactsScreen
import com.mitch.template.ui.screens.contacts.ContactsViewModel
import com.mitch.template.ui.screens.contactdetail.ContactDetailScreen
import com.mitch.template.ui.screens.contactdetail.ContactDetailViewModel
import com.mitch.template.ui.screens.dialer.DialerScreen
import com.mitch.template.ui.screens.history.HistoryScreen
import com.mitch.template.ui.screens.history.HistoryViewModel
import com.mitch.template.ui.screens.speeddial.SpeedDialScreen
import com.mitch.template.ui.screens.speeddial.SpeedDialViewModel
import com.mitch.template.ui.screens.settings.SettingsScreen
import com.mitch.template.ui.screens.settings.SettingsViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Dialer : Screen("dialer", "Dialer", Icons.Default.Call)
    data object History : Screen("history", "History", Icons.Default.History)
    data object Contacts : Screen("contacts", "Contacts", Icons.Default.Contacts)
    data object SpeedDial : Screen("speed_dial", "Speed Dial", Icons.Default.Star)
    data object Analytics : Screen("analytics", "Analytics", Icons.Default.Insights)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    data object Call : Screen("call_screen", "Call", Icons.Default.Call)
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    container: AppContainer,
    callManager: CallManager,
    modifier: Modifier = Modifier,
    initialDialNumber: String? = null
) {
    val context = LocalContext.current

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Handle permission result if needed */ }
    )

    val makeCall = { phoneNumber: String ->
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber"))
            context.startActivity(intent)
        } else {
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    val currentCall by callManager.currentCall.collectAsState()

    LaunchedEffect(currentCall) {
        if (currentCall != null) {
            navController.navigate(Screen.Call.route)
        } else {
            navController.popBackStack(Screen.Call.route, inclusive = true)
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialDialNumber?.let { "dialer?number=$it" } ?: Screen.Dialer.route,
        modifier = modifier
    ) {
        composable(
            "dialer?number={number}",
            arguments = listOf(navArgument("number") { nullable = true })
        ) { backStackEntry ->
            val number = backStackEntry.arguments?.getString("number")
            DialerScreen(initialNumber = number, onCall = makeCall)
        }
        composable(Screen.History.route) {
            val viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(container.phoneAppRepository))
            HistoryScreen(viewModel = viewModel, onLogClick = { number -> navController.navigate("dialer?number=$number") })
        }
        composable(Screen.Contacts.route) {
            val viewModel: ContactsViewModel = viewModel(factory = ContactsViewModel.Factory(container.phoneAppRepository))
            ContactsScreen(viewModel = viewModel, onContactClick = { id -> navController.navigate("contact_detail/$id") })
        }
        composable(Screen.SpeedDial.route) {
            val viewModel: SpeedDialViewModel = viewModel(factory = SpeedDialViewModel.Factory(container.phoneAppRepository))
            SpeedDialScreen(viewModel = viewModel, onCall = makeCall)
        }
        composable(Screen.Analytics.route) {
            val viewModel: AnalyticsViewModel = viewModel(factory = AnalyticsViewModel.Factory(container.phoneAppRepository))
            AnalyticsScreen(viewModel = viewModel)
        }
        composable(Screen.Settings.route) {
            val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container.phoneAppRepository))
            SettingsScreen(viewModel = viewModel)
        }
        composable(
            "contact_detail/{contactId}",
            arguments = listOf(navArgument("contactId") { type = androidx.navigation.NavType.LongType })
        ) { backStackEntry ->
            val contactId = backStackEntry.arguments?.getLong("contactId")
            if (contactId != null) {
                val viewModel: ContactDetailViewModel = viewModel(factory = ContactDetailViewModel.Factory(contactId, container.phoneAppRepository))
                ContactDetailScreen(
                    viewModel = viewModel,
                    onCall = makeCall,
                    onDeleted = { navController.popBackStack() }
                )
            }
        }
        composable(Screen.Call.route) {
            val viewModel: CallViewModel = viewModel(factory = CallViewModel.Factory(callManager))
            CallScreen(viewModel = viewModel)
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(Screen.Dialer, Screen.History, Screen.Contacts, Screen.SpeedDial, Screen.Analytics, Screen.Settings)
    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { screen ->
            NavigationBarItem(
                icon = { Icon(screen.icon, contentDescription = null) },
                label = { Text(screen.title) },
                selected = currentRoute?.startsWith(screen.route) == true,
                onClick = {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}