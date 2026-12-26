package com.epeius.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ProxyUriParserTest {

    @Test
    fun parseVlessRealityIpv6() {
        val raw = "vless://11111111-2222-3333-4444-555555555555@[2001:db8::1]:443" +
            "?security=reality&sni=www.example.com&fp=chrome&pbk=PUBKEY123&sid=abcd&flow=xtls-rprx-vision" +
            "&type=tcp&alpn=h2,http%2F1.1#HK%20Reality"
        val node = ProxyUriParser.parse(raw)
        assertNotNull(node)
        node!!
        assertEquals("vless", node.type)
        assertEquals("HK Reality", node.name)
        assertEquals("2001:db8::1", node.server)
        assertEquals(443, node.port)
        assertEquals("11111111-2222-3333-4444-555555555555", node.uuid)
        assertTrue(node.tls)
        assertEquals("www.example.com", node.sni)
        assertEquals("chrome", node.clientFingerprint)
        assertEquals("PUBKEY123", node.realityPublicKey)
        assertEquals("abcd", node.realityShortId)
        assertEquals("xtls-rprx-vision", node.flow)
        assertEquals(listOf("h2", "http/1.1"), node.alpn)
    }

    @Test
    fun parseVmessWsBase64UrlNoPadding() {
        val json = """{"v":"2","ps":"SG-WS","add":"sg.example.com","port":"8443","id":"uuid-1","scy":"auto","net":"ws","host":"cdn.example.com","path":"/ws","tls":"tls","sni":"cdn.example.com","fp":"safari","alpn":"h2,http/1.1"}"""
        val b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(Charsets.UTF_8))
        val node = ProxyUriParser.parse("vmess://$b64")
        assertNotNull(node)
        node!!
        assertEquals("vmess", node.type)
        assertEquals("SG-WS", node.name)
        assertEquals("sg.example.com", node.server)
        assertEquals(8443, node.port)
        assertEquals("ws", node.network)
        assertEquals("/ws", node.wsPath)
        assertEquals("cdn.example.com", node.wsHost)
        assertTrue(node.tls)
        assertEquals("safari", node.clientFingerprint)
        assertEquals(listOf("h2", "http/1.1"), node.alpn)
    }

    @Test
    fun parseTrojanGrpcAndHysteria2Obfs() {
        val trojan = ProxyUriParser.parse(
            "trojan://p%40ss%3Aword@tr.example.com:443?sni=tr.example.com&type=grpc&serviceName=mygrpc&allowInsecure=1#TR"
        )!!
        assertEquals("trojan", trojan.type)
        assertEquals("p@ss:word", trojan.password)
        assertEquals("grpc", trojan.network)
        assertEquals("mygrpc", trojan.grpcServiceName)
        assertTrue(trojan.skipCertVerify)

        val hy2 = ProxyUriParser.parse(
            "hy2://secret@hy.example.com:8443?sni=hy.example.com&obfs=salamander&obfs-password=obfspw&insecure=1#HY2"
        )!!
        assertEquals("hysteria2", hy2.type)
        assertEquals("secret", hy2.password)
        assertEquals("salamander", hy2.obfs)
        assertEquals("obfspw", hy2.obfsPassword)
        assertTrue(hy2.skipCertVerify)
    }

    @Test
    fun parseShadowsocksSip002WithPluginIpv6AndSpecialChars() {
        val creds = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("aes-256-gcm:p@ss:w/rd+1=".toByteArray(Charsets.UTF_8))
        val raw = "ss://$creds@[::1]:8388?plugin=obfs-local%3Bobfs%3Dhttp%3Bobfs-host%3Dwww.bing.com#SS-Obfs"
        val node = ProxyUriParser.parse(raw)!!
        assertEquals("ss", node.type)
        assertEquals("SS-Obfs", node.name)
        assertEquals("::1", node.server)
        assertEquals(8388, node.port)
        assertEquals("aes-256-gcm", node.cipher)
        assertEquals("p@ss:w/rd+1=", node.password)
        assertEquals("obfs", node.plugin)
        assertEquals("http", node.pluginOpts["mode"])
        assertEquals("www.bing.com", node.pluginOpts["host"])
    }

    @Test
    fun parseShadowsocksLegacyBase64Url() {
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("chacha20-ietf-poly1305:mysecret@ss.example.com:1234".toByteArray(Charsets.UTF_8))
        val node = ProxyUriParser.parse("ss://$payload#Legacy")!!
        assertEquals("ss", node.type)
        assertEquals("ss.example.com", node.server)
        assertEquals(1234, node.port)
        assertEquals("chacha20-ietf-poly1305", node.cipher)
        assertEquals("mysecret", node.password)
    }

    @Test
    fun parseTuicSocks5HttpAndInvalid() {
        val tuic = ProxyUriParser.parse("tuic://uuid-x:pass%3Ay@t.example.com:443?sni=t.example.com&alpn=h3#TUIC")!!
        assertEquals("tuic", tuic.type)
        assertEquals("uuid-x", tuic.uuid)
        assertEquals("pass:y", tuic.password)
        assertEquals(listOf("h3"), tuic.alpn)

        val socks = ProxyUriParser.parse("socks5://user:p%40ss@127.0.0.1:1080#Local")!!
        assertEquals("socks5", socks.type)
        assertEquals("user", socks.username)
        assertEquals("p@ss", socks.password)
        assertEquals(1080, socks.port)

        val http = ProxyUriParser.parse("https://u:p@proxy.example.com:8443#HTTPS")!!
        assertEquals("http", http.type)
        assertTrue(http.tls)

        assertNull(ProxyUriParser.parse("invalid://foo"))
        assertNull(ProxyUriParser.parse(""))
    }

    @Test
    fun parseVmessHandlesValidAndMalformedUnicodeEscapes() {
        val validJson = """{"v":"2","ps":"HK\u0020Node","add":"hk.example.com","port":"443","id":"u1"}"""
        val validB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(validJson.toByteArray(Charsets.UTF_8))
        val valid = ProxyUriParser.parse("vmess://$validB64")
        assertNotNull(valid)
        assertEquals("HK Node", valid!!.name)

        val badJson = """{"v":"2","ps":"Bad\uZZZZNode","add":"hk.example.com","port":"443","id":"u1"}"""
        val badB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(badJson.toByteArray(Charsets.UTF_8))
        val bad = ProxyUriParser.parse("vmess://$badB64")
        assertNotNull(bad)
        assertEquals("Bad\\uZZZZNode", bad!!.name)
    }
}
