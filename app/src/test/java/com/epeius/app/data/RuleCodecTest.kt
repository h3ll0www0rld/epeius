package com.epeius.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleCodecTest {

    @Test
    fun extractRootDomainHandlesSubdomainsPortsAndMultiPartTlds() {
        assertEquals("google.com", RuleCodec.extractRootDomain("www.google.com"))
        assertEquals("google.com", RuleCodec.extractRootDomain("a.b.c.Google.COM.:443"))
        assertEquals("example.co.uk", RuleCodec.extractRootDomain("api.sub.example.co.uk"))
        assertEquals("taobao.com.cn", RuleCodec.extractRootDomain("img.taobao.com.cn"))
        assertEquals("example.co.jp", RuleCodec.extractRootDomain("news.example.co.jp"))
        assertEquals("localhost", RuleCodec.extractRootDomain("localhost"))
        assertEquals("1.1.1.1", RuleCodec.extractRootDomain("1.1.1.1:443"))
        assertEquals("2001:db8::1", RuleCodec.extractRootDomain("[2001:db8::1]:443"))
    }

    @Test
    fun isIpAddressChecksIpv4AndIpv6() {
        assertTrue(RuleCodec.isIpAddress("192.168.1.1"))
        assertTrue(RuleCodec.isIpAddress("2001:db8::1"))
        assertTrue(RuleCodec.isIpAddress("[fe80::1]"))
        assertFalse(RuleCodec.isIpAddress("999.1.1.1"))
        assertFalse(RuleCodec.isIpAddress("example.com"))
        assertFalse(RuleCodec.isIpAddress(""))
    }

    @Test
    fun formatRuleStringHandlesMatchAndNoResolve() {
        assertEquals("MATCH,FINAL", RuleCodec.formatRuleString("match", "ignored", "FINAL", noResolve = true))
        assertEquals(
            "IP-CIDR,192.168.0.0/16,DIRECT,no-resolve",
            RuleCodec.formatRuleString("IP-CIDR", "192.168.0.0/16", "DIRECT", noResolve = true)
        )
        assertEquals(
            "DOMAIN-SUFFIX,example.com,PROXY",
            RuleCodec.formatRuleString("DOMAIN-SUFFIX", "example.com", "PROXY", noResolve = true)
        )
    }

    @Test
    fun insertAndMoveRules() {
        val base = listOf("DOMAIN,a.com,DIRECT", "MATCH,PROXY")
        assertEquals(
            listOf("DOMAIN,top.com,REJECT", "DOMAIN,a.com,DIRECT", "MATCH,PROXY"),
            RuleCodec.insertRule(base, "DOMAIN,top.com,REJECT", insertTop = true)
        )
        assertEquals(
            listOf("DOMAIN,a.com,DIRECT", "DOMAIN,mid.com,PROXY", "MATCH,PROXY"),
            RuleCodec.insertRule(base, "DOMAIN,mid.com,PROXY", insertTop = false)
        )
        assertEquals(
            listOf("MATCH,PROXY", "DOMAIN,a.com,DIRECT"),
            RuleCodec.moveRule(base, 0, 1)
        )
    }
}
