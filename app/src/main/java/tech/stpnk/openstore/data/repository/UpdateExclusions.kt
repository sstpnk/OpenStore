package tech.stpnk.openstore.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

data class ExcludedApp(val packageName: String, val name: String, val iconUrl: String?)

class UpdateExclusions(context: Context) {
    val preferences: SharedPreferences = context.applicationContext.getSharedPreferences("update_exclusions", Context.MODE_PRIVATE)

    val packages: Set<String>
        get() = preferences.getStringSet("packages", emptySet())?.toSet().orEmpty()

    fun contains(packageName: String): Boolean = packageName in packages

    fun add(packageName: String, name: String, iconUrl: String?) {
        preferences.edit {
            putString("name:$packageName", name)
            putString("icon:$packageName", iconUrl)
            putStringSet("packages", packages + packageName)
        }
    }

    fun remove(packageName: String) {
        preferences.edit {
            remove("name:$packageName")
            remove("icon:$packageName")
            putStringSet("packages", packages - packageName)
        }
    }

    fun entries(): List<ExcludedApp> = packages.map { packageName ->
        ExcludedApp(packageName, preferences.getString("name:$packageName", packageName) ?: packageName,
            preferences.getString("icon:$packageName", null))
    }.sortedBy { it.name.lowercase() }
}
