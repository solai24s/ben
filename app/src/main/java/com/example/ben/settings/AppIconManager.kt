package com.example.ben.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.ben.MainActivity
import com.example.ben.R

/**
 * Change App Icon (SPEC_PART2 §8). IMPLEMENTED BUT HIDDEN: nothing in the UI calls this yet.
 * To enable it, add a row in App Settings → Defaults that opens an icon picker listing [icons]
 * and calls [setIcon].
 *
 * Each icon is an `activity-alias` of MainActivity in AndroidManifest.xml, with only one enabled
 * at a time. To add an icon: add its adaptive + monochrome mipmap, a disabled alias in the
 * manifest, and an entry here.
 */
class AppIconManager(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    /** One launcher icon: its alias in the manifest (relative to the code package) and its art. */
    enum class AppIcon(val alias: String, @DrawableRes val preview: Int) {
        Default(".IconDefault", R.mipmap.ic_launcher),
    }

    /** Every icon the user can choose from. */
    val icons: List<AppIcon> = AppIcon.entries

    /** The icon shown in the launcher now. */
    fun current(): AppIcon = icons.firstOrNull { isEnabled(it) } ?: AppIcon.Default

    /**
     * Switches the launcher icon. The new alias is enabled before the old ones are disabled, so
     * Ben always has a launcher entry. Launchers may take a moment to update (and some move or
     * remove the home-screen shortcut).
     */
    fun setIcon(icon: AppIcon) {
        setEnabled(icon, true)
        icons.filter { it != icon }.forEach { setEnabled(it, false) }
    }

    private fun componentOf(icon: AppIcon) =
        ComponentName(appContext.packageName, MainActivity::class.java.`package`!!.name + icon.alias)

    private fun isEnabled(icon: AppIcon): Boolean =
        when (packageManager.getComponentEnabledSetting(componentOf(icon))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> icon == AppIcon.Default // as declared in the manifest
        }

    private fun setEnabled(icon: AppIcon, enabled: Boolean) {
        packageManager.setComponentEnabledSetting(
            componentOf(icon),
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
