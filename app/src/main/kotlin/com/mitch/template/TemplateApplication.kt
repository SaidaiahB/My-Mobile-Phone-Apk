package com.mitch.template

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.StrictMode
import android.os.StrictMode.ThreadPolicy.Builder
import com.mitch.template.di.AppContainer
import com.mitch.template.di.DefaultDependenciesProvider
import com.mitch.template.di.DependenciesProvider
import timber.log.Timber

class TemplateApplication : Application() {

    // AppContainer instance used by the rest of classes to obtain dependencies
    lateinit var container: AppContainer

    lateinit var dependenciesProvider: DependenciesProvider

    override fun onCreate() {
        super.onCreate()
        dependenciesProvider = DefaultDependenciesProvider(this)

        container = AppContainer(this)
        if (isDebuggable()) {
            Timber.plant(Timber.DebugTree())
            setStrictModePolicy()
        }
    }

    /**
     * Set a thread policy that detects all potential problems on the main thread, such as network
     * and disk access.
     *
     * If a problem is found, the offending call will be logged.
     */
    private fun setStrictModePolicy() {
        StrictMode.setThreadPolicy(
            Builder().detectAll().penaltyLog().build()
        )
    }

    /**
     * Return true if the application is debuggable.
     */
    private fun isDebuggable(): Boolean {
        return 0 != applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE
    }
}
