package com.example.platform

import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates short grace periods after a user intentionally chooses to continue
 * or uses Emergency Bypass so TOVI never loops or nags repeatedly.
 */
object InterventionGraceRegistry {
    private val allowedUntilByPackage = ConcurrentHashMap<String, Long>()
    private val lastPromptAtByPackage = ConcurrentHashMap<String, Long>()

    fun grantGrace(packageName: String, durationMinutes: Int) {
        if (packageName.isBlank()) return
        val durationMs = durationMinutes.coerceAtLeast(1) * 60_000L
        allowedUntilByPackage[packageName] = System.currentTimeMillis() + durationMs
    }

    fun isInGraceWindow(packageName: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val until = allowedUntilByPackage[packageName] ?: return false
        return if (nowMillis < until) {
            true
        } else {
            allowedUntilByPackage.remove(packageName)
            false
        }
    }

    fun canPromptNow(packageName: String, minCooldownMs: Long = 10_000L): Boolean {
        val last = lastPromptAtByPackage[packageName] ?: return true
        return (System.currentTimeMillis() - last) >= minCooldownMs
    }

    fun markPrompted(packageName: String) {
        if (packageName.isBlank()) return
        lastPromptAtByPackage[packageName] = System.currentTimeMillis()
    }

    fun clearAll() {
        allowedUntilByPackage.clear()
        lastPromptAtByPackage.clear()
    }
}
