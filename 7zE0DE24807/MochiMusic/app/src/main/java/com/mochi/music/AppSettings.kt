package com.mochi.music

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Ajustes del usuario (se guardan en el teléfono y la interfaz reacciona al instante). */
object AppSettings {
    /** Rojo "Apple Music". */
    const val DEFAULT_ACCENT = 0xFFFA2D48.toInt()

    private lateinit var prefs: SharedPreferences

    var accent by mutableIntStateOf(DEFAULT_ACCENT)
        private set

    /** 0 = AMOLED (negro puro), 1 = Oscuro, 2 = Claro. */
    var mode by mutableIntStateOf(ThemeMode.AMOLED)
        private set

    private val enabled = mutableStateMapOf<String, Boolean>()

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("mochi_settings", Context.MODE_PRIVATE)
        accent = prefs.getInt("accent_v2", DEFAULT_ACCENT)
        mode = prefs.getInt("theme_mode", ThemeMode.AMOLED)
        ModuleRegistry.all.forEach {
            enabled[it.id] = prefs.getBoolean("mod_${it.id}", it.defaultEnabled)
        }
        HistoryStore.init(ctx)
    }

    fun updateAccent(argb: Int) {
        accent = argb
        prefs.edit().putInt("accent_v2", argb).apply()
    }

    fun updateMode(v: Int) {
        mode = v
        prefs.edit().putInt("theme_mode", v).apply()
    }

    fun isModuleEnabled(m: MochiModule): Boolean = enabled[m.id] ?: m.defaultEnabled

    fun setModuleEnabled(m: MochiModule, v: Boolean) {
        enabled[m.id] = v
        prefs.edit().putBoolean("mod_${m.id}", v).apply()
    }
}
