package com.mochi.music

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Historial y conteo de reproducciones. Alimenta "Escuchado recientemente",
 * "Más escuchadas" e "Historial" en Inicio. Se guarda en el teléfono.
 */
object HistoryStore {
    private lateinit var prefs: SharedPreferences

    /** Ids de canciones, la más reciente primero. */
    var recent by mutableStateOf<List<Long>>(emptyList())
        private set

    /** Reproducciones por id de canción. */
    var plays by mutableStateOf<Map<Long, Int>>(emptyMap())
        private set

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("mochi_stats", Context.MODE_PRIVATE)
        recent = (prefs.getString("recent", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
        val map = HashMap<Long, Int>()
        for ((k, v) in prefs.all) {
            if (k.startsWith("plays_") && v is Int) {
                k.removePrefix("plays_").toLongOrNull()?.let { map[it] = v }
            }
        }
        plays = map
    }

    fun record(id: Long) {
        val n = (plays[id] ?: 0) + 1
        plays = plays + (id to n)
        recent = (listOf(id) + recent.filter { it != id }).take(40)
        prefs.edit()
            .putInt("plays_$id", n)
            .putString("recent", recent.joinToString(","))
            .apply()
    }
}
