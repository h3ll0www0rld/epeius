package com.epeius.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsUrlCodecTest {

    @Test
    fun parseAndBuildDohWithFlags() {
        val raw = "https://cloudflare-dns.com/custom-dns#PROXY&h3=true&ecs=1.2.3.0/24&skip-cert-verify=true"
        val spec = DnsUrlCodec.parse(raw)
        assertEquals(DnsProtocol.DOH, spec.protocol)
        assertEquals("cloudflare-dns.com", spec.host)
        assertEquals("/custom-dns", spec.path)
        assertEquals("PROXY", spec.policy)
        assertTrue(spec.h3)
        assertEquals("1.2.3.0/24", spec.ecs)
        assertTrue(spec.skipCertVerify)
        assertEquals(raw, DnsUrlCodec.build(spec))
    }

    @Test
    fun parseBareIpAsUdp() {
        val spec = DnsUrlCodec.parse("223.5.5.5")
        assertEquals(DnsProtocol.UDP, spec.protocol)
        assertEquals("223.5.5.5", spec.host)
        assertEquals("", spec.policy)
        assertFalse(spec.h3)
        assertEquals("udp://223.5.5.5", DnsUrlCodec.build(spec))
    }

    @Test
    fun parseDotDoqDhcpAndSystem() {
        val dot = DnsUrlCodec.parse("tls://223.5.5.5:853#DIRECT")
        assertEquals(DnsProtocol.DOT, dot.protocol)
        assertEquals("223.5.5.5:853", dot.host)
        assertEquals("DIRECT", dot.policy)
        assertEquals("tls://223.5.5.5:853#DIRECT", DnsUrlCodec.build(dot))

        val doq = DnsUrlCodec.parse("quic://dns.adguard.com:853")
        assertEquals(DnsProtocol.DOQ, doq.protocol)
        assertEquals("dns.adguard.com:853", doq.host)
        assertEquals("quic://dns.adguard.com:853", DnsUrlCodec.build(doq))

        val sys = DnsUrlCodec.parse("system")
        assertEquals(DnsProtocol.DHCP, sys.protocol)
        assertEquals("system", sys.host)
        assertEquals("system", DnsUrlCodec.build(sys))

        val dhcp = DnsUrlCodec.parse("dhcp://wlan0#DIRECT")
        assertEquals(DnsProtocol.DHCP, dhcp.protocol)
        assertEquals("wlan0", dhcp.host)
        assertEquals("DIRECT", dhcp.policy)
        assertEquals("dhcp://wlan0#DIRECT", DnsUrlCodec.build(dhcp))
    }

    @Test
    fun dohAutoAppendsDefaultPathAndPreservesExtraParams() {
        val built = DnsUrlCodec.build(DnsServerSpec(DnsProtocol.DOH, "dns.google", path = "", h3 = true))
        assertEquals("https://dns.google/dns-query#h3=true", built)

        val ipv6Doh = DnsUrlCodec.parse("https://[2606:4700:4700::1111]/dns-query#MyGroup&foo=bar")
        assertEquals(DnsProtocol.DOH, ipv6Doh.protocol)
        assertEquals("[2606:4700:4700::1111]", ipv6Doh.host)
        assertEquals("/dns-query", ipv6Doh.path)
        assertEquals("MyGroup", ipv6Doh.policy)
        assertEquals("bar", ipv6Doh.extraParams["foo"])
        assertEquals("https://[2606:4700:4700::1111]/dns-query#MyGroup&foo=bar", DnsUrlCodec.build(ipv6Doh))
    }

    @Test
    fun nonDohDropsH3Flag() {
        val built = DnsUrlCodec.build(DnsServerSpec(DnsProtocol.DOT, "1.1.1.1:853", h3 = true))
        assertEquals("tls://1.1.1.1:853", built)
    }

    @Test
    fun presetsRoundTripCleanly() {
        DnsPresets.forEach { preset ->
            val built = DnsUrlCodec.build(preset.spec)
            assertTrue("Empty URL for ${preset.label}", built.isNotBlank())
            val reparsed = DnsUrlCodec.parse(built)
            assertEquals(preset.spec.protocol, reparsed.protocol)
            assertEquals(preset.spec.host, reparsed.host)
        }
    }
}
