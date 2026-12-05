package com.example.shortlink.domain.service

import com.example.shortlink.domain.exception.InvalidUrlException
import com.example.shortlink.domain.model.Url
import java.net.InetAddress

/**
 * Pure URL policy: scheme allow-list plus literal-only rejection of internal /
 * reserved hosts. No DNS resolution is performed.
 */
class UrlPolicy(
    private val allowedSchemes: Set<String>,
) {
    fun validate(raw: String): Url {
        val parsed = Url.tryParse(raw)
            ?: throw InvalidUrlException("URL is not a valid absolute URI")

        val scheme = raw.trim().substringBefore(':').lowercase()
        if (scheme !in allowedSchemes) {
            throw InvalidUrlException("Scheme '$scheme' is not allowed")
        }

        val host = parsed.host
            ?: throw InvalidUrlException("URL has no host")

        if (isInternalHost(host)) {
            throw InvalidUrlException("Host '$host' is an internal or reserved address")
        }
        return parsed
    }

    private fun isInternalHost(host: String): Boolean {
        val h = host.lowercase().removeSuffix(".")
        if (h in LOCAL_NAMES || LOCAL_NAMES.any { h.endsWith(it) }) return true
        if (h in METADATA_HOSTS) return true
        return isPrivateIpLiteral(h)
    }

    private fun isPrivateIpLiteral(host: String): Boolean {
        // Only attempt IP parsing for likely-IP hosts (avoid DNS lookups).
        val looksLikeIp = host.contains(':') || host.all { it.isDigit() || it == '.' }
        if (!looksLikeIp) return false
        val address = try {
            InetAddress.getByName(host)
        } catch (_: Exception) {
            return false
        }
        return address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            isReservedIpv4(address)
    }

    private fun isReservedIpv4(address: InetAddress): Boolean {
        val bytes = address.address
        if (bytes.size != 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        return when {
            b0 == 0 -> true                                  // 0.0.0.0/8
            b0 == 100 && b1 in 64..127 -> true               // 100.64/10 CGNAT
            b0 in 224..255 -> true                           // multicast/reserved
            b0 == 169 && b1 == 254 -> true                   // link-local
            else -> false
        }
    }

    companion object {
        private val LOCAL_NAMES = setOf("localhost", ".localhost", ".local", ".internal")
        private val METADATA_HOSTS = setOf("metadata.google.internal", "169.254.169.254")
    }
}
