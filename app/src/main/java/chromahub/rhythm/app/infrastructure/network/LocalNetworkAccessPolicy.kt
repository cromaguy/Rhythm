/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.network

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Policy and runtime-permission helpers for Android 17+ (`ACCESS_LOCAL_NETWORK`) LAN access
 * and local/private hostname classification across streaming clients.
 */
object LocalNetworkAccessPolicy {

    const val ACCESS_LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    const val LOCAL_NETWORK_MIN_SDK = 37

    private val IPV4_LITERAL_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val LOCAL_ONLY_DNS_SUFFIXES = listOf(
        ".local",
        ".localdomain",
        ".lan",
        ".home",
        ".home.arpa",
        ".mesh",
        ".internal",
        ".host",
        ".priv"
    )

    fun extractHost(serverUrl: String): String? {
        val trimmed = serverUrl.trim()
        if (trimmed.isEmpty()) return null

        val withoutScheme = trimmed
            .substringAfter("://", missingDelimiterValue = trimmed)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        val authority = withoutScheme.substringAfterLast('@')
        if (authority.isEmpty()) return null

        val host = if (authority.startsWith('[')) {
            authority.substringAfter('[').substringBefore(']')
        } else if (authority.count { it == ':' } > 1) {
            // Bare IPv6 literal without brackets or explicit port.
            authority
        } else {
            authority.substringBefore(':')
        }

        return host.trim().trimEnd('.').lowercase().takeIf { it.isNotEmpty() }
    }

    fun isLocalOnlyDnsHost(host: String): Boolean {
        val normalized = host.trim().trimStart('[').trimEnd(']').trimEnd('.').lowercase()
        if (normalized.isEmpty()) return false
        return normalized == "localhost" ||
            !normalized.contains('.') ||
            LOCAL_ONLY_DNS_SUFFIXES.any { normalized.endsWith(it) }
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val lower = host.trim().trimStart('[').trimEnd(']').trimEnd('.').lowercase()
        if (lower.isEmpty()) return false

        if (isLocalOnlyDnsHost(lower) || lower.endsWith(".ts.net")) {
            return true
        }

        if (lower == "::1" || lower.startsWith("fe80:") || lower.startsWith("fd") || lower.startsWith("fc")) {
            return true
        }

        val parts = lower.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { part ->
            val value = part.toIntOrNull() ?: return false
            if (value !in 0..255) return false
            value
        }

        val first = octets[0]
        val second = octets[1]
        return first == 10 ||
            (first == 172 && second in 16..31) ||
            (first == 192 && second == 168) ||
            first == 127 ||
            (first == 169 && second == 254) ||
            (first == 100 && second in 64..127)
    }

    fun requiresLocalNetworkPermission(serverUrl: String): Boolean {
        val host = extractHost(serverUrl) ?: return false
        return isPrivateOrLocalHost(host)
    }

    fun isDomainServerUrl(serverUrl: String): Boolean {
        val host = extractHost(serverUrl) ?: return false
        return !IPV4_LITERAL_REGEX.matches(host) && !host.contains(':') && host != "localhost"
    }

    fun isLanReachabilityFailure(throwable: Throwable): Boolean {
        return generateSequence(throwable) { it.cause }.any { cause ->
            when (cause) {
                is ConnectException,
                is SocketTimeoutException,
                is UnknownHostException,
                is SocketException -> true
                is IOException -> {
                    val msg = cause.message?.lowercase().orEmpty()
                    msg.contains("connect") ||
                        msg.contains("timeout") ||
                        msg.contains("timed out") ||
                        msg.contains("eperm") ||
                        msg.contains("operation not permitted") ||
                        msg.contains("network is unreachable") ||
                        msg.contains("host is unreachable")
                }
                else -> false
            }
        }
    }

    fun isBlockedByMissingLocalNetworkPermission(
        sdkInt: Int,
        serverUrl: String,
        hasPermission: Boolean
    ): Boolean {
        return sdkInt >= LOCAL_NETWORK_MIN_SDK &&
            !hasPermission &&
            requiresLocalNetworkPermission(serverUrl)
    }

    fun isFailureDueToMissingLocalNetworkPermission(
        sdkInt: Int,
        hasPermission: Boolean,
        throwable: Throwable
    ): Boolean {
        return sdkInt >= LOCAL_NETWORK_MIN_SDK &&
            !hasPermission &&
            isLanReachabilityFailure(throwable)
    }

    fun hasLocalNetworkPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_MIN_SDK) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            context,
            ACCESS_LOCAL_NETWORK_PERMISSION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun needsLocalNetworkPermission(context: Context, serverUrl: String): Boolean {
        return isBlockedByMissingLocalNetworkPermission(
            sdkInt = Build.VERSION.SDK_INT,
            serverUrl = serverUrl,
            hasPermission = hasLocalNetworkPermission(context)
        )
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
