package com.babadogan.aynacast.tv

import com.babadogan.aynacast.tv.pairing.PinLockout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockoutTest {

    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour
    // Any instant: the tests only move relative to it.
    private val start = 1_000_000_000_000L

    /** Enters wrong codes as fast as the lock allows and returns how many got through in [durationMs]. */
    private fun guessesWithin(lockout: PinLockout, durationMs: Long): Int {
        var now = start
        var guesses = 0
        while (now - start < durationMs) {
            if (lockout.isLocked(now)) {
                now += lockout.remainingMs(now)
                continue
            }
            lockout.registerFailure(now)
            guesses++
            now += 1_000L // a guess takes a second
        }
        return guesses
    }

    @Test
    fun nineWrongCodesLockForFiveMinutes() {
        val lockout = PinLockout()
        repeat(8) { assertEquals(0L, lockout.registerFailure(start + it)) }
        assertFalse(lockout.isLocked(start + 8))
        assertEquals(5 * minute, lockout.registerFailure(start + 9))
        assertTrue(lockout.isLocked(start + 9))
        assertTrue(lockout.isLocked(start + 9 + 5 * minute - 1))
        assertFalse(lockout.isLocked(start + 9 + 5 * minute))
        assertEquals(9, lockout.failures(start + 10))
    }

    @Test
    fun theLockDoublesAndTheCountIsNotResetByALock() {
        val lockout = PinLockout()
        var now = start
        repeat(9) { lockout.registerFailure(now++) }
        val expected = listOf(10, 20, 40, 80, 160, 320, 640, 1280, 1440, 1440).map { it * minute }
        for (lockMs in expected) {
            now += lockout.remainingMs(now)
            assertFalse(lockout.isLocked(now))
            // One code's worth of wrong entries (3) is all the next lock takes.
            assertEquals(0L, lockout.registerFailure(now++))
            assertEquals(0L, lockout.registerFailure(now++))
            assertEquals(lockMs, lockout.registerFailure(now))
            assertEquals(lockMs, lockout.remainingMs(now))
        }
        assertEquals(9 + 3 * expected.size, lockout.failures(now))
    }

    @Test
    fun aDayOfGuessingIsBoundedInsteadOfThousands() {
        // The fixed five-minute lock with a counter reset allowed about 2,600 guesses a day.
        assertEquals(33, guessesWithin(PinLockout(), day))
        // From then on: one round of 3 per 24-hour lock.
        val thirtyDays = guessesWithin(PinLockout(), 30 * day)
        assertTrue("guesses in 30 days: $thirtyDays", thirtyDays <= 33 + 3 * 30)
    }

    @Test
    fun aRightCodeStartsTheCountAgain() {
        val lockout = PinLockout()
        repeat(8) { lockout.registerFailure(start + it) }
        lockout.registerSuccess()
        assertEquals(PinLockout.State(), lockout.state)
        repeat(8) { assertEquals(0L, lockout.registerFailure(start + 100 + it)) }
        assertFalse(lockout.isLocked(start + 200))
    }

    @Test
    fun aQuietWeekStartsTheCountAgainButALockDoesNot() {
        val lockout = PinLockout()
        repeat(9) { lockout.registerFailure(start + it) }
        // Just after the lock: still counted, the next round locks for longer.
        val afterLock = start + 6 * minute
        assertEquals(9, lockout.failures(afterLock))
        // Six days later: still counted.
        assertEquals(9, lockout.failures(start + 6 * day))
        // A week without a wrong code: forgotten.
        val later = start + 8 * day
        assertEquals(0, lockout.failures(later))
        repeat(8) { assertEquals(0L, lockout.registerFailure(later + it)) }
        assertEquals(8, lockout.failures(later + 8))
    }

    @Test
    fun theStoredStateSurvivesARestart() {
        val before = PinLockout()
        repeat(12) { before.registerFailure(start + it) }
        val stored = before.state
        assertEquals(12, stored.failures)

        val after = PinLockout(stored)
        assertTrue(after.isLocked(start + 12))
        assertEquals(before.remainingMs(start + 60_000), after.remainingMs(start + 60_000))
        // The round reached before the restart continues: 20 minutes after the next three.
        val open = start + 12 + after.remainingMs(start + 12)
        after.registerFailure(open)
        after.registerFailure(open + 1)
        assertEquals(20 * minute, after.registerFailure(open + 2))
    }

    @Test
    fun aClockSetBackCannotLockForLongerThanTheCap() {
        // Locked until an instant far ahead of the clock (the TV booted without the time).
        val lockout = PinLockout(PinLockout.State(failures = 9, lockedUntilMs = start + 400 * day, lastFailureMs = start))
        assertEquals(PinLockout.MAX_LOCKOUT_MS, lockout.remainingMs(start))
        // And a negative count from a damaged store is not trusted.
        assertEquals(0, PinLockout(PinLockout.State(failures = -50)).state.failures)
    }

    @Test
    fun lockDurationsAreCapped() {
        assertEquals(5 * minute, PinLockout.lockoutMs(0))
        assertEquals(10 * minute, PinLockout.lockoutMs(1))
        assertEquals(day, PinLockout.lockoutMs(9))
        assertEquals(day, PinLockout.lockoutMs(1_000))
        assertEquals(5 * minute, PinLockout.lockoutMs(-3))
    }

    @Test
    fun newCodesAreRationed() {
        val lockout = PinLockout()
        repeat(PinLockout.MAX_STARTS_PER_WINDOW) { assertTrue(lockout.allowStart(start + it * 1_000L)) }
        assertFalse(lockout.allowStart(start + 30_000L))
        assertFalse(lockout.allowStart(start + 9 * minute))
        // The window moves on: the first code is ten minutes old.
        assertTrue(lockout.allowStart(start + 10 * minute))
        assertFalse(lockout.allowStart(start + 10 * minute + 1))
        // A clock set back does not leave old entries blocking forever.
        assertTrue(lockout.allowStart(start - day))
    }
}
