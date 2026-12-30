package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Dynamically swaps the device launcher icon between light and dark variants
 * using activity aliases declared in AndroidManifest.xml.
 *
 * Always enables the target alias BEFORE disabling the old one so the app
 * never temporarily disappears from the launcher.
 */
object AppIconSwitcher {
    private const val LIGHT_ALIAS = "com.example.MainActivityLight"
    private const val DARK_ALIAS = "com.example.MainActivityDark"

    fun syncIcon(context: Context, isDarkMode: Boolean) {
        val pm = context.packageManager
        val pkg = context.packageName
        val lightComponent = ComponentName(pkg, LIGHT_ALIAS)
        val darkComponent = ComponentName(pkg, DARK_ALIAS)

        val targetComponent = if (isDarkMode) darkComponent else lightComponent
        val otherComponent = if (isDarkMode) lightComponent else darkComponent

        runCatching {
            val targetState = pm.getComponentEnabledSetting(targetComponent)
            val otherState = pm.getComponentEnabledSetting(otherComponent)

            val isTargetAlreadyEnabled = targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && !isDarkMode)
            val isOtherAlreadyDisabled = otherState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                (otherState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && !isDarkMode)

            if (isTargetAlreadyEnabled && isOtherAlreadyDisabled) return

            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                otherComponent,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
