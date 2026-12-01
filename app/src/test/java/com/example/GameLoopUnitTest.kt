package com.example

import com.example.data.RelayApiService
import com.example.data.VideoMetadataExtractor
import com.example.security.SecureTokenVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLoopUnitTest {

    @Test
    fun `formatDuration formats minutes and hours accurately`() {
        assertEquals("00:00", VideoMetadataExtractor.formatDuration(0L))
        assertEquals("02:15", VideoMetadataExtractor.formatDuration(135_000L))
        assertEquals("01:05:09", VideoMetadataExtractor.formatDuration(3_909_000L))
    }

    @Test
    fun `formatFileSize formats KB MB and GB`() {
        assertEquals("512 KB", VideoMetadataExtractor.formatFileSize(512L * 1024L))
        assertEquals("24.5 MB", VideoMetadataExtractor.formatFileSize((24.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", VideoMetadataExtractor.formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `relay URL validation enforces HTTPS on remote hosts and permits loopback HTTP`() {
        val relay = RelayApiService()
        assertTrue(relay.validateRelayUrl("https://relay.gameloop.example.com/").isSuccess)
        assertTrue(relay.validateRelayUrl("http://10.0.2.2:8787").isSuccess)
        assertTrue(relay.validateRelayUrl("http://localhost:8787").isSuccess)
        assertTrue(relay.validateRelayUrl("http://192.168.1.50:8787").isFailure)
        assertTrue(relay.validateRelayUrl("ftp://invalid.example.com").isFailure)
    }

    @Test
    fun `maskSecret hides middle characters of stream keys`() {
        val masked = SecureTokenVault.maskSecret("abcd-1234-efgh-5678")
        assertTrue(masked.startsWith("abc"))
        assertTrue(masked.endsWith("678"))
        assertTrue(masked.contains("•"))
    }
}
