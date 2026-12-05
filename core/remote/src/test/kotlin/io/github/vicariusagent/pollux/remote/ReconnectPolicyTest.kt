package io.github.vicariusagent.pollux.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class ReconnectPolicyTest {
    @Test
    fun retriesUseIncreasingBoundedBackoff() {
        assertEquals(2_000L, ReconnectPolicy.delayBeforeAttempt(0))
        assertEquals(5_000L, ReconnectPolicy.delayBeforeAttempt(1))
        assertEquals(10_000L, ReconnectPolicy.delayBeforeAttempt(2))
        assertEquals(30_000L, ReconnectPolicy.delayBeforeAttempt(3))
        assertEquals(30_000L, ReconnectPolicy.delayBeforeAttempt(7))
    }

    @Test
    fun retryCountIsBounded() {
        assertEquals(8, ReconnectPolicy.MAX_ATTEMPTS)
    }
}
