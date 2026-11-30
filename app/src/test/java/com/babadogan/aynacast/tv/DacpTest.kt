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

    /** The answer a sender gives to [Dacp.srvQuery]: the question repeated, then one SRV record. */
    private fun srvAnswer(transactionId: Int, port: Int, type: Int = 33, flags: Int = 0x8400): ByteArray {
        val question = Dacp.srvQuery("A1B2C3D4E5F60718", transactionId)
        val out = java.io.ByteArrayOutputStream()
        fun u16(value: Int) {
            out.write((value ushr 8) and 0xFF)
            out.write(value and 0xFF)
        }
        u16(transactionId); u16(flags); u16(1); u16(1); u16(0); u16(0)
        out.write(question, 12, question.size - 12)
        u16(0xC00C) // the name: a pointer to the question's
        u16(type); u16(1); u16(0); u16(120)
        val host = byteArrayOf(5) + "phone".toByteArray(Charsets.US_ASCII) + byteArrayOf(5) + "local".toByteArray(Charsets.US_ASCII) + byteArrayOf(0)
        u16(6 + host.size)
        u16(0); u16(0); u16(port)
        out.write(host, 0, host.size)
        return out.toByteArray()
    }

    @Test
    fun theSenderIsAskedForTheSrvRecordOfItsControlService() {
        val query = Dacp.srvQuery("A1B2C3D4E5F60718", 0x1234)
        // Header: the number, a standard query, one question
        assertEquals(listOf(0x12, 0x34, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0), query.take(12).map { it.toInt() and 0xFF })
        val name = "\u001CiTunes_Ctrl_A1B2C3D4E5F60718\u0005_dacp\u0004_tcp\u0005local\u0000"
        assertEquals(name, String(query, 12, query.size - 16, Charsets.US_ASCII))
        // SRV, class IN
        assertEquals(listOf(0, 33, 0, 1), query.takeLast(4).map { it.toInt() })
    }

    @Test
    fun thePortIsReadFromTheSendersAnswer() {
        val answer = srvAnswer(0x1234, 62337)
        assertEquals(62337, Dacp.srvPort(answer, answer.size, 0x1234))
        // In a larger receive buffer only the bytes that arrived count
        assertEquals(62337, Dacp.srvPort(answer.copyOf(1500), answer.size, 0x1234))
    }

    @Test
    fun anAnswerThatIsNotOursOrIsBrokenGivesNoPort() {
        val answer = srvAnswer(0x1234, 62337)
        // Another question's answer, a question instead of an answer, another record type, port 0
        assertEquals(null, Dacp.srvPort(answer, answer.size, 0x4321))
        val question = srvAnswer(0x1234, 62337, flags = 0)
        assertEquals(null, Dacp.srvPort(question, question.size, 0x1234))
        val text = srvAnswer(0x1234, 62337, type = 16)
        assertEquals(null, Dacp.srvPort(text, text.size, 0x1234))
        val noPort = srvAnswer(0x1234, 0)
        assertEquals(null, Dacp.srvPort(noPort, noPort.size, 0x1234))
        // Cut short anywhere: never a port, never an exception
        for (length in 0 until answer.size) {
            assertEquals("cut at $length", null, Dacp.srvPort(answer, length, 0x1234))
            assertEquals("cut at $length", null, Dacp.srvPort(answer.copyOf(length), length, 0x1234))
        }
        // A length beyond the bytes, and counts that promise more records than there are
        assertEquals(null, Dacp.srvPort(answer, answer.size + 1, 0x1234))
        val greedy = srvAnswer(0x1234, 62337, type = 16).also { it[7] = 9 }
        assertEquals(null, Dacp.srvPort(greedy, greedy.size, 0x1234))
        assertEquals(null, Dacp.srvPort(ByteArray(64) { 0xFF.toByte() }, 64, 0xFFFF))
    }

    @Test
    fun aClassicSenderIsNotAskedToChangeTrack() {
        assertFalse(Dacp.canSkip(classicSender = true))
        assertTrue(Dacp.canSkip(classicSender = false))
    }
}
