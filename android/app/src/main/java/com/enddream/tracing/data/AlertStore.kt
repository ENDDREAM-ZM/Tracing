package com.enddream.tracing.data

data class AlertArm(val station: String, val minutes: Int)

object AlertStore {

    private val armed = HashMap<String, AlertArm>()

    private fun key(line: String, dir: Int): String = "$line|$dir"

    fun get(line: String, dir: Int): String? = armed[key(line, dir)]?.station

    fun minutes(line: String, dir: Int): Int = armed[key(line, dir)]?.minutes ?: 0

    fun arm(line: String, dir: Int, station: String, minutes: Int) {
        armed[key(line, dir)] = AlertArm(station, minutes.coerceIn(1, 60))
    }

    fun set(line: String, dir: Int, station: String?) {
        val k = key(line, dir)
        if (station.isNullOrBlank()) armed.remove(k) else armed[k] = AlertArm(station, 3)
    }

    fun clear(line: String, dir: Int) {
        armed.remove(key(line, dir))
    }
}
