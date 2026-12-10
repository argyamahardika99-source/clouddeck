package com.fiz.clouddeck

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class MacroType { TAP, SWIPE, WAIT }

data class MacroAction(
    val type: MacroType = MacroType.TAP,
    val xPct: Float = 0.5f,
    val yPct: Float = 0.5f,
    val x2Pct: Float = 0.5f,
    val y2Pct: Float = 0.5f,
    val durationMs: Long = 80
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("t", type.name)
        put("x", xPct.toDouble())
        put("y", yPct.toDouble())
        put("x2", x2Pct.toDouble())
        put("y2", y2Pct.toDouble())
        put("d", durationMs)
    }

    companion object {
        fun fromJson(o: JSONObject): MacroAction = MacroAction(
            type = try { MacroType.valueOf(o.optString("t", "TAP")) } catch (e: Exception) { MacroType.TAP },
            xPct = o.optDouble("x", 0.5).toFloat(),
            yPct = o.optDouble("y", 0.5).toFloat(),
            x2Pct = o.optDouble("x2", 0.5).toFloat(),
            y2Pct = o.optDouble("y2", 0.5).toFloat(),
            durationMs = o.optLong("d", 80)
        )
    }
}

data class Macro(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Macro",
    val actions: List<MacroAction> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        val arr = JSONArray()
        actions.forEach { arr.put(it.toJson()) }
        put("actions", arr)
    }

    companion object {
        fun fromJson(o: JSONObject): Macro {
            val arr = o.optJSONArray("actions") ?: JSONArray()
            val list = (0 until arr.length()).map { MacroAction.fromJson(arr.getJSONObject(it)) }
            return Macro(
                id = o.optString("id", UUID.randomUUID().toString()),
                label = o.optString("label", "Macro"),
                actions = list
            )
        }
    }
}
