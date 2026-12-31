package com.alwaysmod.mutelio.core

object Versions {
    private const val CHECK_EVERY = 12 * 60 * TimeRules.MINUTE

    /** Also due when [last] is ahead of [now], as the clock has been put back. */
    fun checkDue(last: Long, now: Long) = now - last !in 0 until CHECK_EVERY

    private fun parse(version: String): List<Int>? =
        version.removePrefix("v").split(".").map { it.toIntOrNull() ?: return null }.takeIf { it.size == 3 }

    fun isNewer(candidate: String, installed: String): Boolean {
        val a = parse(candidate) ?: return false
        val b = parse(installed) ?: return false
        return a.zip(b).firstOrNull { (x, y) -> x != y }?.let { (x, y) -> x > y } ?: false
    }
}
