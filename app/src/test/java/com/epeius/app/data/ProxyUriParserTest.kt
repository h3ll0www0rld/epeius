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

    @Test
    fun parseVlessRealityXhttpWithExtraXmux() {
        val raw = "vless://30f83189-c00f-4da7-9800-000000000001@64.186.2.1:443" +
            "?security=reality&type=xhttp&path=%2Fb2badaee%2Fabc&host=x.example.com&mode=stream-one" +
            "&packetEncoding=xudp&sni=sniper-tech.com&fp=chrome&sid=98fa764b&pbk=0rjvbPUBKEY" +
            "&support-x25519mlkem768=true&tfo=1" +
            "&extra=%7B%22noGRPCHeader%22%3Atrue%2C%22xPaddingBytes%22%3A%22100-200%22%2C" +
            "%22note%22%3A%22a%2Cb%7Dc%22%2C" +
            "%22xmux%22%3A%7B%22maxConcurrency%22%3A%2216-32%22%2C%22maxConnections%22%3A%220%22%2C" +
            "%22cMaxReuseTimes%22%3A%225-10%22%2C%22hMaxRequestTimes%22%3A%22600-900%22%2C" +
            "%22hMaxReusableSecs%22%3A%221800-3000%22%2C%22hKeepAlivePeriod%22%3A45%7D%7D" +
            "#%F0%9F%87%BA%F0%9F%87%B8%20DMIT%20%E7%BE%8E%E5%9B%BD"
        val node = ProxyUriParser.parse(raw)
        assertNotNull(node)
        node!!
        assertEquals("vless", node.type)
        assertEquals("🇺🇸 DMIT 美国", node.name)
        assertEquals("64.186.2.1", node.server)
        assertEquals(443, node.port)
        assertEquals("30f83189-c00f-4da7-9800-000000000001", node.uuid)
        assertTrue(node.tls)
        assertTrue(node.tfo)
        assertEquals("xudp", node.packetEncoding)
        assertEquals("sniper-tech.com", node.sni)
        assertEquals("chrome", node.clientFingerprint)
        assertEquals("98fa764b", node.realityShortId)
        assertEquals("0rjvbPUBKEY", node.realityPublicKey)
        assertTrue(node.realitySupportX25519Mlkem768)
        assertEquals("xhttp", node.network)
        assertEquals("/b2badaee/abc", node.xhttpPath)
        assertEquals("x.example.com", node.xhttpHost)
        assertEquals("stream-one", node.xhttpMode)
        assertTrue(node.xhttpNoGrpcHeader)
        assertEquals("100-200", node.xhttpPaddingBytes)
        assertEquals("16-32", node.xhttpReuseSettings.maxConcurrency)
        assertEquals("0", node.xhttpReuseSettings.maxConnections)
        assertEquals("5-10", node.xhttpReuseSettings.cMaxReuseTimes)
        assertEquals("600-900", node.xhttpReuseSettings.hMaxRequestTimes)
        assertEquals("1800-3000", node.xhttpReuseSettings.hMaxReusableSecs)
        assertEquals(45, node.xhttpReuseSettings.hKeepAlivePeriod)
    }

    @Test
    fun parseNaiveUris() {
        val httpsNode = ProxyUriParser.parse(
            "naive+https://alice:p%40ss@proxy.example.com:8443?sni=cdn.example.com&udp-over-tcp=1&udp-over-tcp-version=2#NV-HTTPS"
        )!!
        assertEquals("naive", httpsNode.type)
        assertEquals("NV-HTTPS", httpsNode.name)
        assertEquals("alice", httpsNode.username)
        assertEquals("p@ss", httpsNode.password)
        assertEquals("proxy.example.com", httpsNode.server)
        assertEquals(8443, httpsNode.port)
        assertEquals("https", httpsNode.naive.protocol)
        assertEquals("cdn.example.com", httpsNode.sni)
        assertTrue(httpsNode.udp)
        assertTrue(httpsNode.naive.udpOverTcp)
        assertEquals(2, httpsNode.naive.udpOverTcpVersion)

        val quicNode = ProxyUriParser.parse("naive+quic://u:p@q.example.com#NV-QUIC")!!
        assertEquals("quic", quicNode.naive.protocol)
        assertEquals(443, quicNode.port)

        val httpNode = ProxyUriParser.parse("naive+http://u:p@h.example.com?sni=ignored.example.com#NV-HTTP")!!
        assertEquals("http", httpNode.naive.protocol)
        assertEquals(80, httpNode.port)
        assertEquals("", httpNode.sni)

        val overrideHttp = ProxyUriParser.parse("naive+https://u:p@h.example.com?protocol=http#NV-OVR")!!
        assertEquals("http", overrideHttp.naive.protocol)
        assertEquals(80, overrideHttp.port)
        assertEquals("", overrideHttp.sni)
    }
}
