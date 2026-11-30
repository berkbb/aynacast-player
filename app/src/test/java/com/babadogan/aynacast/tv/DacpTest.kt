package com.babadogan.aynacast.tv

import com.babadogan.aynacast.tv.service.Dacp
import com.babadogan.aynacast.tv.service.castSeekTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DacpTest {

    @Test
    fun onlyTheSendersOwnAlphabetReachesTheRequest() {
        assertTrue(Dacp.isValidId("A1B2C3D4E5F60718"))
        assertTrue(Dacp.isValidId("a1b2c3"))
        assertFalse(Dacp.isValidId(""))
        assertFalse(Dacp.isValidId("A1B2 C3"))
        assertFalse(Dacp.isValidId("A1\r\nHost: x"))
        assertFalse(Dacp.isValidId("G123"))
        assertFalse(Dacp.isValidId("A".repeat(33)))

        assertTrue(Dacp.isValidToken("1986535575"))
        assertFalse(Dacp.isValidToken(""))
        assertFalse(Dacp.isValidToken("12 34"))
        assertFalse(Dacp.isValidToken("1\r\nX: y"))
        assertFalse(Dacp.isValidToken("-5"))
        assertFalse(Dacp.isValidToken("1".repeat(21)))
    }

    @Test
    fun theControlServiceIsNamedAfterTheDacpId() {
        assertTrue(Dacp.matches("iTunes_Ctrl_A1B2C3D4E5F60718", "A1B2C3D4E5F60718"))
        assertTrue(Dacp.matches("iTunes_Ctrl_a1b2c3d4e5f60718", "A1B2C3D4E5F60718"))
        assertFalse(Dacp.matches("iTunes_Ctrl_FFFFFFFFFFFFFFFF", "A1B2C3D4E5F60718"))
        assertFalse(Dacp.matches("A1B2C3D4E5F60718", "A1B2C3D4E5F60718"))
        assertFalse(Dacp.matches(null, "A1B2C3D4E5F60718"))
    }

    @Test
    fun aCommandIsOnePlainRequestWithTheActiveRemoteNumber() {
        assertEquals(
            "GET /ctrl-int/1/pause HTTP/1.1\r\nHost: 192.168.1.20\r\nActive-Remote: 1986535575\r\nConnection: close\r\n\r\n",
            Dacp.request(Dacp.Command.PAUSE, "1986535575", "192.168.1.20")
        )
        assertEquals(listOf("play", "pause", "nextitem", "previtem"), Dacp.Command.entries.map { it.path })
    }

    @Test
    fun onlyA2xxAnswerCountsAsAccepted() {
        assertTrue(Dacp.isSuccess("HTTP/1.1 204 No Content"))
        assertTrue(Dacp.isSuccess("HTTP/1.1 200 OK"))
        assertTrue(Dacp.isSuccess("HTTP/1.0 204"))
        assertFalse(Dacp.isSuccess("HTTP/1.1 403 Forbidden"))
        assertFalse(Dacp.isSuccess("HTTP/1.1 500 Internal Server Error"))
        assertFalse(Dacp.isSuccess("garbage"))
        assertFalse(Dacp.isSuccess(null))
    }

    @Test
    fun aCastStepStaysInsideTheMedia() {
        assertEquals(70.0, castSeekTarget(60.0, 10.0, 300.0), 0.0)
        assertEquals(50.0, castSeekTarget(60.0, -10.0, 300.0), 0.0)
        assertEquals(0.0, castSeekTarget(4.0, -10.0, 300.0), 0.0)
        assertEquals(300.0, castSeekTarget(295.0, 10.0, 300.0), 0.0)
        // Length not known yet: only the start is a limit
        assertEquals(305.0, castSeekTarget(295.0, 10.0, 0.0), 0.0)
        // A position asked for outright (no step) is kept inside too
        assertEquals(300.0, castSeekTarget(900.0, 0.0, 300.0), 0.0)
    }

    @Test
    fun aClassicSenderIsNotAskedToChangeTrack() {
        assertFalse(Dacp.canSkip(classicSender = true))
        assertTrue(Dacp.canSkip(classicSender = false))
    }
}
