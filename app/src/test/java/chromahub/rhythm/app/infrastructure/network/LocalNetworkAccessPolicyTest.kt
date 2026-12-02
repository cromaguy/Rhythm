/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class LocalNetworkAccessPolicyTest {

    @Test
    fun extractHost_handlesFullSchemelessIpv6AndCredentialUrls() {
        assertEquals("192.168.1.50", LocalNetworkAccessPolicy.extractHost("http://192.168.1.50:4533/rest"))
        assertEquals("192.168.1.50", LocalNetworkAccessPolicy.extractHost("192.168.1.50:4533"))
        assertEquals("navidrome.local", LocalNetworkAccessPolicy.extractHost("  HTTPS://NAVIDROME.LOCAL.:4533/music "))
        assertEquals("10.0.0.5", LocalNetworkAccessPolicy.extractHost("https://user:pass@10.0.0.5:8096"))
        assertEquals("fe80::1", LocalNetworkAccessPolicy.extractHost("http://[fe80::1]:4533/music"))
        assertEquals("::1", LocalNetworkAccessPolicy.extractHost("::1"))
        assertNull(LocalNetworkAccessPolicy.extractHost("   "))
    }

    @Test
    fun requiresLocalNetworkPermission_classifiesPrivateAndPublicUrlsAccurately() {
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://192.168.68.111:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("10.0.0.12:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://172.16.0.5:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://172.31.255.1:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://169.254.1.20:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://100.64.0.8:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://navidrome.local:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("https://music.lan/subsonic"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://server.home.arpa"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://[fe80::1]:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://fd00::1:4533"))
        assertTrue(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://navidrome:4533"))

        assertFalse(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("https://music.example.com"))
        assertFalse(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("https://172.32.0.1:4533"))
        assertFalse(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("https://8.8.8.8:4533"))
        assertFalse(LocalNetworkAccessPolicy.requiresLocalNetworkPermission("http://192.168.1.999:4533"))
        assertFalse(LocalNetworkAccessPolicy.requiresLocalNetworkPermission(""))
    }

    @Test
    fun isLocalOnlyDnsHost_and_isDomainServerUrl_behaveConsistently() {
        assertTrue(LocalNetworkAccessPolicy.isLocalOnlyDnsHost("navidrome.local"))
        assertTrue(LocalNetworkAccessPolicy.isLocalOnlyDnsHost("server.home.arpa"))
        assertFalse(LocalNetworkAccessPolicy.isLocalOnlyDnsHost("node.ts.net"))
        assertFalse(LocalNetworkAccessPolicy.isLocalOnlyDnsHost("music.example.com"))

        assertFalse(LocalNetworkAccessPolicy.isDomainServerUrl("http://192.168.1.50:4533"))
        assertFalse(LocalNetworkAccessPolicy.isDomainServerUrl("http://[::1]:4533"))
        assertFalse(LocalNetworkAccessPolicy.isDomainServerUrl("http://localhost:4533"))
        assertTrue(LocalNetworkAccessPolicy.isDomainServerUrl("https://music.example.com"))
    }

    @Test
    fun android17LocalNetworkPermissionChecks_onlyTriggerAtSdk37PlusWhenDenied() {
        assertFalse(
            LocalNetworkAccessPolicy.isBlockedByMissingLocalNetworkPermission(
                sdkInt = 36,
                serverUrl = "http://192.168.1.50:4533",
                hasPermission = false
            )
        )
        assertTrue(
            LocalNetworkAccessPolicy.isBlockedByMissingLocalNetworkPermission(
                sdkInt = 37,
                serverUrl = "192.168.1.50:4533",
                hasPermission = false
            )
        )
        assertTrue(
            LocalNetworkAccessPolicy.isBlockedByMissingLocalNetworkPermission(
                sdkInt = 37,
                serverUrl = "http://navidrome.local:4533",
                hasPermission = false
            )
        )
        assertFalse(
            LocalNetworkAccessPolicy.isBlockedByMissingLocalNetworkPermission(
                sdkInt = 37,
                serverUrl = "http://192.168.1.50:4533",
                hasPermission = true
            )
        )
        assertFalse(
            LocalNetworkAccessPolicy.isBlockedByMissingLocalNetworkPermission(
                sdkInt = 37,
                serverUrl = "https://navidrome.example.com",
                hasPermission = false
            )
        )
    }

    @Test
    fun isFailureDueToMissingLocalNetworkPermission_detectsTimeoutAndWrappedConnectErrors() {
        assertTrue(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = false,
                throwable = SocketTimeoutException("failed to connect to /192.168.1.50")
            )
        )
        assertTrue(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = false,
                throwable = RuntimeException("wrap", ConnectException("EPERM (Operation not permitted)"))
            )
        )
        assertTrue(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = false,
                throwable = UnknownHostException("navidrome.local")
            )
        )
        assertTrue(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = false,
                throwable = IOException("sendto failed: EPERM (Operation not permitted)")
            )
        )
        assertFalse(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = true,
                throwable = SocketTimeoutException("timeout")
            )
        )
        assertFalse(
            LocalNetworkAccessPolicy.isFailureDueToMissingLocalNetworkPermission(
                sdkInt = 37,
                hasPermission = false,
                throwable = IllegalArgumentException("Incorrect username or password")
            )
        )
    }
}
