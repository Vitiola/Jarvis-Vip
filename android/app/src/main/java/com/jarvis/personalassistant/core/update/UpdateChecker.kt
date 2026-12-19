package com.jarvis.personalassistant.core.update

/**
 * Pure semantic version comparator for GitHub Releases update checking.
 * Updates are never installed silently — users are directed to the official APK link.
 */
object SemverComparator {
    fun compare(current: String, candidate: String): Int {
        val a = parse(current)
        val b = parse(candidate)
        for (i in 0 until 3) {
            val diff = a[i].compareTo(b[i])
            if (diff != 0) return diff
        }
        return 0
    }

    fun isNewer(current: String, candidate: String): Boolean =
        compare(current, candidate) < 0

    private fun parse(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = clean.split(".").map { it.toIntOrNull() ?: 0 }
        return listOf(
            parts.getOrElse(0) { 0 },
            parts.getOrElse(1) { 0 },
            parts.getOrElse(2) { 0 }
        )
    }
}
