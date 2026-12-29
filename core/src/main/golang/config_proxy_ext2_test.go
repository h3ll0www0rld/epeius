package main

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestMieruPortRangeAndSnellConstraints(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	if err := os.WriteFile(cfgPath, []byte("proxies: []\n"), 0o600); err != nil {
		t.Fatal(err)
	}

	mieruJSON := `{
		"name":"MR","type":"mieru","server":"mr.example.com","port":2999,"udp":true,
		"username":"u","password":"p",
		"mieru":{"portRange":"2090-2099","transport":"UDP","multiplexing":"MULTIPLEXING_HIGH","handshakeMode":"HANDSHAKE_NO_WAIT","trafficPattern":"AAA="}
	}`
	if err := UpsertProxy(cfgPath, "", mieruJSON); err != nil {
		t.Fatal(err)
	}
	raw, _ := os.ReadFile(cfgPath)
	out := string(raw)
	if strings.Contains(out, "\n    port:") || !strings.Contains(out, "port-range: 2090-2099") || !strings.Contains(out, "transport: UDP") {
		t.Fatalf("expected port removed when port-range set:\n%s", out)
	}

	// Snell v6 strips http/tls obfs, keeps userkey/mode/reuse
	snellV6 := `{
		"name":"SN","type":"snell","server":"sn.example.com","port":443,"udp":true,
		"snell":{"psk":"secret","version":6,"userKey":"uk","reuse":true,"mode":"unshaped","obfsMode":"tls","obfsHost":"a.com"}
	}`
	if err := UpsertProxy(cfgPath, "", snellV6); err != nil {
		t.Fatal(err)
	}
	raw2, _ := os.ReadFile(cfgPath)
	out2 := string(raw2)
	for _, want := range []string{"version: 6", "userkey: uk", "mode: unshaped", "reuse: true"} {
		if !strings.Contains(out2, want) {
			t.Fatalf("expected %q in snell v6:\n%s", want, out2)
		}
	}
	if strings.Contains(out2, "obfs-opts:") {
		t.Fatalf("expected tls obfs removed on snell v6:\n%s", out2)
	}

	// Snell v2 strips udp, userkey, mode, reuse
	snellV2 := `{
		"name":"SN","type":"snell","server":"sn.example.com","port":443,"udp":true,
		"snell":{"psk":"secret","version":2,"userKey":"uk","reuse":true,"mode":"unshaped","obfsMode":"http","obfsHost":"b.com"}
	}`
	if err := UpsertProxy(cfgPath, "SN", snellV2); err != nil {
		t.Fatal(err)
	}
	raw3, _ := os.ReadFile(cfgPath)
	out3 := string(raw3)
	for _, gone := range []string{"userkey:", "reuse:", "mode: unshaped"} {
		if strings.Contains(out3, gone) {
			t.Fatalf("expected %q removed on snell v2:\n%s", gone, out3)
		}
	}
	if !strings.Contains(out3, "mode: http") || !strings.Contains(out3, "host: b.com") {
		t.Fatalf("expected http obfs kept on snell v2:\n%s", out3)
	}
	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if m.CustomProxies[1].Snell.ObfsMode != "http" || m.CustomProxies[0].Mieru.PortRange != "2090-2099" {
		t.Fatalf("unexpected round-trip models: %+v", m.CustomProxies)
	}

	// Snell version == 0 (default v1) must also strip udp.
	snellDefault := `{
		"name":"SN0","type":"snell","server":"sn0.example.com","port":443,"udp":true,
		"snell":{"psk":"secret","version":0}
	}`
	if err := UpsertProxy(cfgPath, "", snellDefault); err != nil {
		t.Fatal(err)
	}
	raw4, _ := os.ReadFile(cfgPath)
	idx := strings.Index(string(raw4), "name: SN0")
	if idx < 0 || strings.Contains(string(raw4)[idx:], "udp:") {
		t.Fatalf("expected udp stripped on snell default version (0):\n%s", string(raw4))
	}
}

func TestAnyTlsSshShadowQuicTrustTunnelMasqueRoundTrip(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	if err := os.WriteFile(cfgPath, []byte("proxies: []\n"), 0o600); err != nil {
		t.Fatal(err)
	}

	nodes := []string{
		`{"name":"AT","type":"anytls","server":"at.example.com","port":443,"udp":true,"password":"pw","sni":"at.example.com","anytls":{"idleSessionCheckInterval":30,"idleSessionTimeout":30,"minIdleSession":2,"disableReuse":true,"ech":{"enable":true,"queryServerName":"ech.example.com"}}}`,
		`{"name":"SH","type":"ssh","server":"sh.example.com","port":22,"username":"root","privateKey":"KEY","ssh":{"privateKeyPassphrase":"pp","hostKey":["ssh-ed25519 AAA"],"hostKeyAlgorithms":["ssh-ed25519"]}}`,
		`{"name":"SQ","type":"shadowquic","server":"sq.example.com","port":443,"username":"u","password":"p","sni":"sq.example.com","alpn":["h3"],"shadowquic":{"udpOverStream":true,"zeroRtt":true,"keepAliveInterval":10000,"congestionController":"bbr","up":"50 Mbps","down":"100 Mbps","cwnd":32,"bbrProfile":"aggressive","disableMtuDiscovery":true}}`,
		`{"name":"TT","type":"trusttunnel","server":"tt.example.com","port":443,"udp":true,"username":"u","password":"p","trusttunnel":{"healthCheck":true,"quic":true,"congestionController":"cubic","bbrProfile":"aggressive","maxConnections":8,"minStreams":5,"maxStreams":10}}`,
		`{"name":"MQ","type":"masque","server":"162.159.198.1","port":443,"udp":true,"privateKey":"priv","publicKey":"pub","masque":{"ip":"172.16.0.2","mtu":1280,"network":"h3-l4proxy","remoteDnsResolve":true,"dns":["1.1.1.1"]}}`,
	}
	for _, js := range nodes {
		if err := UpsertProxy(cfgPath, "", js); err != nil {
			t.Fatalf("UpsertProxy failed for %s: %v", js, err)
		}
	}
	raw, _ := os.ReadFile(cfgPath)
	out := string(raw)
	for _, want := range []string{
		"disable-reuse: true", "idle-session-check-interval: 30",
		"private-key-passphrase: pp", "host-key-algorithms:",
		"udp-over-stream: true", "bbr-profile: aggressive",
		"max-streams: 10", "health-check: true",
		"network: h3-l4proxy", "remote-dns-resolve: true",
	} {
		if !strings.Contains(out, want) {
			t.Fatalf("expected %q in:\n%s", want, out)
		}
	}
	for _, gone := range []string{"max-connections:", "min-streams:"} {
		if strings.Contains(out, gone) {
			t.Fatalf("expected %q removed when max-streams set:\n%s", gone, out)
		}
	}

	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if len(m.CustomProxies) != 5 {
		t.Fatalf("expected 5 proxies, got %d", len(m.CustomProxies))
	}
	if !m.CustomProxies[0].AnyTLS.DisableReuse ||
		m.CustomProxies[1].Ssh.HostKeyAlgorithms[0] != "ssh-ed25519" ||
		m.CustomProxies[2].ShadowQuic.BBRProfile != "aggressive" ||
		m.CustomProxies[3].TrustTunnel.BBRProfile != "" ||
		!m.CustomProxies[4].Masque.RemoteDnsResolve {
		t.Fatalf("unexpected round-trip models: %+v", m.CustomProxies)
	}
}
