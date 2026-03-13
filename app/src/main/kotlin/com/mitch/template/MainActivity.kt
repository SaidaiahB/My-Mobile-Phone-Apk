package com.mitch.template

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.mitch.template.ui.designsystem.TemplateTheme
import com.mitch.template.ui.screens.MainScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                    startActivityForResult(intent, 1)
                }
            }
        } else {
            // For older Android versions, use TelecomManager.ACTION_CHANGE_DEFAULT_DIALER
            // intent logic here if needed.
        }

        val container = (application as TemplateApplication).container
        val callManager = container.callManager
        val initialDialNumber = extractDialNumber(intent)
        // Block on startup to get the initial theme correctly.
        // In a more complex app, you might show a splash screen while this loads.
        val initialTheme = runBlocking { container.phoneAppRepository.themePreference.first() }

        setContent {
            val theme by container.phoneAppRepository.themePreference.collectAsState(initial = initialTheme)
            val useDarkTheme = when (theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            TemplateTheme(isThemeDark = useDarkTheme) {
                MainScreen(container, callManager, initialDialNumber)
            }
        }
    }

    private fun extractDialNumber(intent: Intent?): String? {
        val data: Uri = intent?.data ?: return null
        return if (data.scheme == "tel") data.schemeSpecificPart else null
    }
}
