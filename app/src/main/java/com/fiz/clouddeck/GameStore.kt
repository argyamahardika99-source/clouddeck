package com.fiz.clouddeck

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class GameStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("clouddeck_v1", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val gamesType = object : TypeToken<List<Game>>() {}.type

    fun all(): List<Game> {
        val json = prefs.getString("games", "[]") ?: "[]"
        return try { gson.fromJson<List<Game>>(json, gamesType) ?: emptyList() }
        catch (e: Exception) { emptyList() }
    }

    fun save(list: List<Game>) {
        prefs.edit().putString("games", gson.toJson(list)).apply()
    }

    fun add(g: Game) {
        val l = all().toMutableList()
        l.add(g)
        save(l)
    }

    fun update(g: Game) {
        val l = all().toMutableList()
        val i = l.indexOfFirst { it.id == g.id }
        if (i >= 0) l[i] = g
        save(l)
    }

    fun delete(id: String) {
        val l = all().toMutableList()
        l.removeAll { it.id == id }
        save(l)
    }

    fun get(id: String): Game? = all().firstOrNull { it.id == id }
}
