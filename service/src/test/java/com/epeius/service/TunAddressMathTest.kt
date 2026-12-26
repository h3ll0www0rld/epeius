package com.epeius.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TunAddressMathTest {

    @Test
    fun slash30AvoidsBroadcast() {
        assertEquals("198.18.0.2", TunAddressMath.pickSubnetDnsIpv4("198.18.0.1", 30))
        assertEquals("198.18.0.1", TunAddressMath.pickSubnetDnsIpv4("198.18.0.2", 30))
    }

    @Test
    fun slash24AndSlash16PickValidHost() {
        assertEquals("10.0.0.2", TunAddressMath.pickSubnetDnsIpv4("10.0.0.1", 24))
        assertEquals("10.0.0.1", TunAddressMath.pickSubnetDnsIpv4("10.0.0.254", 24))
        assertEquals("198.18.0.2", TunAddressMath.pickSubnetDnsIpv4("198.18.0.1", 16))
    }

    @Test
    fun slash31UsesPeerAndSlash32OrInvalidReturnsNull() {
        assertEquals("10.0.0.1", TunAddressMath.pickSubnetDnsIpv4("10.0.0.0", 31))
        assertEquals("10.0.0.0", TunAddressMath.pickSubnetDnsIpv4("10.0.0.1", 31))
        assertNull(TunAddressMath.pickSubnetDnsIpv4("10.0.0.1", 32))
        assertNull(TunAddressMath.pickSubnetDnsIpv4("not-an-ip", 30))
        assertNull(TunAddressMath.pickSubnetDnsIpv4("999.0.0.1", 24))
    }
}
