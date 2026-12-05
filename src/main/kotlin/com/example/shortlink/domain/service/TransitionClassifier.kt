package com.example.shortlink.domain.service

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import com.example.shortlink.domain.model.Url

/**
 * Pure classifier for request signals. Absent -> EMPTY, unparseable -> UNKNOWN,
 * parseable-but-unmatched -> OTHER.
 */
class TransitionClassifier(
    private val ruHosts: Set<String>,
) {
    fun classifyDevice(userAgent: String?): DeviceType {
        if (userAgent == null || userAgent.isBlank()) return DeviceType.EMPTY
        val ua = userAgent.lowercase()
        return when {
            ua.contains("tablet") || ua.contains("ipad") -> DeviceType.TABLET
            ua.contains("mobi") || ua.contains("android") || ua.contains("iphone") -> DeviceType.MOBILE
            ua.contains("windows") || ua.contains("macintosh") ||
                ua.contains("x11") || ua.contains("linux") -> DeviceType.DESKTOP
            else -> DeviceType.OTHER
        }
    }

    fun classifySource(referer: String?): TrafficSource {
        if (referer == null || referer.isBlank()) return TrafficSource.EMPTY
        val url = Url.tryParse(referer) ?: return TrafficSource.UNKNOWN
        val host = url.host ?: return TrafficSource.UNKNOWN
        val normalized = host.lowercase().removeSuffix(".")
        return if (normalized in ruHosts || normalized.endsWith(".ru") || normalized.endsWith(".рф")) {
            TrafficSource.RUSSIA
        } else {
            TrafficSource.OTHER
        }
    }
}
