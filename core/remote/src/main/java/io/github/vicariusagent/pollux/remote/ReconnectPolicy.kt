package io.github.vicariusagent.pollux.remote

/** Small bounded retry policy shared by automatic reconnection and its unit tests. */
internal object ReconnectPolicy {
    const val MAX_ATTEMPTS = 8

    fun delayBeforeAttempt(attempt: Int): Long = when (attempt) {
        0 -> 2_000L
        1 -> 5_000L
        2 -> 10_000L
        else -> 30_000L
    }
}
