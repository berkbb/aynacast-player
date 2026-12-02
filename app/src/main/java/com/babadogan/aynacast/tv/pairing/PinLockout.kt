package com.babadogan.aynacast.tv.pairing

/**
 * Keeps the 10,000 on-screen codes from being tried over the network: counts wrong codes and
 * decides how long pairing stays locked. Pure logic; the caller passes the time (wall clock, ms)
 * and stores [state], so a restart of the app or the TV does not start the count again.
 *
 * [FAILURES_BEFORE_LOCK] wrong codes lock pairing for [BASE_LOCKOUT_MS]. After a lock every further
 * [FAILURES_PER_LOCKED_ROUND] wrong codes (one code's worth) lock it again for twice as long, up to
 * [MAX_LOCKOUT_MS]. The count only returns to zero with a right code, after [QUIET_RESET_MS]
 * without a wrong one, or when it is cleared on the TV. That is 33 guesses on the first day and
 * 3 a day from then on, where a fixed five-minute lock allowed about 2,600 a day.
 *
 * New codes are rationed as well ([MAX_STARTS_PER_WINDOW] per [START_WINDOW_MS]): any device on the
 * network can ask for one, and each puts the code screen in front of whatever the TV is showing.
 */
class PinLockout(initial: State = State()) {

    /** What survives a restart. [failures]: wrong codes since the last right one. */
    data class State(val failures: Int = 0, val lockedUntilMs: Long = 0L, val lastFailureMs: Long = 0L)

    var state: State = initial.copy(failures = initial.failures.coerceAtLeast(0))
        private set

    private val recentStartsMs = ArrayDeque<Long>()

    /** Time left on the lock, 0 when pairing is open. Never more than [MAX_LOCKOUT_MS], so a clock set back cannot extend it. */
    fun remainingMs(nowMs: Long): Long = (state.lockedUntilMs - nowMs).coerceIn(0L, MAX_LOCKOUT_MS)

    fun isLocked(nowMs: Long): Boolean = remainingMs(nowMs) > 0L

    /** Wrong codes counted at [nowMs]: 0 again once [QUIET_RESET_MS] passed without one. */
    fun failures(nowMs: Long): Int = if (quietSince(nowMs)) 0 else state.failures

    /** A wrong code. Returns how long pairing is locked from now (ms), or 0 when it stays open. */
    fun registerFailure(nowMs: Long): Long {
        val failures = failures(nowMs) + 1
        val pastLimit = failures - FAILURES_BEFORE_LOCK
        val locks = pastLimit >= 0 && pastLimit % FAILURES_PER_LOCKED_ROUND == 0
        val lockMs = if (locks) lockoutMs(round = pastLimit / FAILURES_PER_LOCKED_ROUND) else 0L
        state = State(
            failures = failures,
            lockedUntilMs = if (locks) nowMs + lockMs else state.lockedUntilMs,
            lastFailureMs = nowMs
        )
        return lockMs
    }

    /** A right code (or a paired sender's right password): the count starts again. */
    fun registerSuccess() {
        state = State()
    }

    /** Whether a new code may be shown at [nowMs]; counts it when it may. */
    fun allowStart(nowMs: Long): Boolean {
        // Entries from the future (clock set back) are dropped with the expired ones.
        recentStartsMs.removeAll { it > nowMs || nowMs - it >= START_WINDOW_MS }
        if (recentStartsMs.size >= MAX_STARTS_PER_WINDOW) return false
        recentStartsMs.addLast(nowMs)
        return true
    }

    private fun quietSince(nowMs: Long): Boolean =
        state.failures > 0 && nowMs - state.lastFailureMs >= QUIET_RESET_MS

    companion object {
        const val FAILURES_BEFORE_LOCK = 9
        const val FAILURES_PER_LOCKED_ROUND = 3
        const val BASE_LOCKOUT_MS = 5 * 60_000L
        const val MAX_LOCKOUT_MS = 24 * 60 * 60_000L
        const val QUIET_RESET_MS = 7 * 24 * 60 * 60_000L
        const val MAX_STARTS_PER_WINDOW = 6
        const val START_WINDOW_MS = 10 * 60_000L

        /** Lock for the [round]-th lock in a row (0-based): 5 minutes, doubled each time, capped. */
        fun lockoutMs(round: Int): Long {
            // 2^9 * 5 minutes already exceeds the cap; the guard also keeps the shift from overflowing.
            if (round >= 9) return MAX_LOCKOUT_MS
            return (BASE_LOCKOUT_MS shl round.coerceAtLeast(0)).coerceAtMost(MAX_LOCKOUT_MS)
        }
    }
}
