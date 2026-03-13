package com.mitch.template.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.mitch.template.data.CallManager
import com.mitch.template.di.AppContainer
import com.mitch.template.ui.navigation.AppNavigation
import com.mitch.template.ui.navigation.BottomNavigationBar

@Composable
fun MainScreen(
    container: AppContainer,
    callManager: CallManager,
    initialDialNumber: String? = null
) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { BottomNavigationBar(navController = navController) }
    ) { innerPadding ->
        AppNavigation(
            navController = navController,
            container = container,
            callManager = callManager,
            modifier = Modifier.padding(innerPadding),
            initialDialNumber = initialDialNumber
        )
    }
}