package dev.mitype.xiaoaitweaks

import android.content.Context
import android.content.SharedPreferences
import de.robv.android.xposed.XSharedPreferences

object ModulePrefs {
    const val FILE = "xiaoai_tweaks"
    const val MATERIAL = "advanced_material"
    const val ROUNDED = "rounded_corners"
    const val MODERATION = "disable_voice_moderation"

    @JvmStatic fun writable(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    @Volatile private var remote: XSharedPreferences? = null

    @JvmStatic fun read(key: String, defaultValue: Boolean): Boolean = try {
        val prefs = remote ?: XSharedPreferences(BuildConfig.APPLICATION_ID, FILE).also { remote = it }
        prefs.reload()
        prefs.getBoolean(key, defaultValue)
    } catch (_: Throwable) {
        defaultValue
    }
}
