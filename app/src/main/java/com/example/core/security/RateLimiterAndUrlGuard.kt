package com.example.core.security

import java.net.URI
import java.util.concurrent.ConcurrentHashMap

/**
 * Sliding-window client-side rate limiter to prevent rapid accidental duplicate submissions
 * and protect free-tier Firestore write quotas.
 */
class SecurityRateLimiter(
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val buckets = ConcurrentHashMap<String, ArrayDeque<Long>>()

    @Synchronized
    fun checkAndRecord(actionKey: String, maxRequests: Int, windowMs: Long): Boolean {
        val now = clock()
        val queue = buckets.getOrPut(actionKey) { ArrayDeque() }
        while (queue.isNotEmpty() && now - queue.first() >= windowMs) {
            queue.removeFirst()
        }
        if (queue.size >= maxRequests) {
            return false
        }
        queue.addLast(now)
        return true
    }

    fun reset() {
        buckets.clear()
    }
}

/**
 * Enforces HTTPS-only external redirects restricted to verified official Indian grievance portals.
 */
object UrlSafetyGuard {
    private val ALLOWED_OFFICIAL_HOSTS = setOf(
        "consumerhelpline.gov.in",
        "edaakhil.nic.in",
        "cms.rbi.org.in",
        "npci.org.in",
        "cybercrime.gov.in",
        "pgportal.gov.in",
        "bimabharosa.irdai.gov.in",
        "scores.sebi.gov.in",
        "airsewa.gov.in",
        "railmadad.indianrailways.gov.in"
    )

    fun isSafeOfficialHttpsUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
            scheme == "https" && host in ALLOWED_OFFICIAL_HOSTS
        } catch (_: Exception) {
            false
        }
    }
}
