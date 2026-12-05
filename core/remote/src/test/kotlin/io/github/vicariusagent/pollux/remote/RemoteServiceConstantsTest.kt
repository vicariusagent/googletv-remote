package io.github.vicariusagent.pollux.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteServiceConstantsTest {
    @Test
    fun androidTvRemoteServiceUsesItsDedicatedMdnsType() {
        assertEquals("_androidtvremote2._tcp.", AndroidTvService.serviceType)
    }

    @Test
    fun pairingAndRemoteChannelsUseDistinctPorts() {
        assertEquals(6467, AndroidTvService.pairingPort)
        assertEquals(6466, AndroidTvService.remotePort)
    }
}
