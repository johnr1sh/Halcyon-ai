package com.halcyon.core

import java.net.URI

/** Validates the user-configured provider origin before credentials are attached to a request. */
object ProviderEndpointPolicy {
    fun isValidBaseUrl(value: String): Boolean {
        if (value.isBlank() || value.length > 2_048) return false
        val parsed = runCatching { URI(value.trim().trimEnd('/')) }.getOrNull() ?: return false
        val port = parsed.port
        return parsed.isAbsolute && !parsed.isOpaque &&
            parsed.scheme.equals("https", ignoreCase = true) &&
            !parsed.host.isNullOrBlank() && parsed.userInfo == null &&
            parsed.rawQuery == null && parsed.rawFragment == null &&
            (port == -1 || port in 1..65_535)
    }
}
