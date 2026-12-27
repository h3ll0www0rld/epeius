package main

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestVlessRealityXhttpRoundTripAndUnknownPreservation(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	initial := `proxies:
  - name: DMIT-US
    type: vless
    server: 64.186.2.1
    port: 443
    uuid: 30f83189-c00f-4da7-9800-000000000001
    packet-encoding: xudp
    client-fingerprint: chrome
    tls: true
    servername: sniper-tech.com
    reality-opts:
      public-key: pubkey123
      short-id: 98fa764b
      support-x25519mlkem768: true
    network: xhttp
    udp: true
    tfo: true
    xhttp-opts:
      path: /b2badaee
      download-settings:
        path: /dl
      reuse-settings:
        max-concurrency: 16-32
        h-max-request-times: 600-900
        h-max-reusable-secs: 1800-3000
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}

	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatalf("ReadConfigModel failed: %v", err)
	}
	if len(m.CustomProxies) != 1 {
		t.Fatalf("expected 1 proxy, got %d", len(m.CustomProxies))
	}
	p := m.CustomProxies[0]
	if !p.TFO || p.PacketEncoding != "xudp" || !p.RealitySupportX25519MLKEM ||
		p.Network != "xhttp" || p.XHTTPPath != "/b2badaee" ||
		p.XHTTPReuseSettings.MaxConcurrency != "16-32" ||
		p.XHTTPReuseSettings.HMaxRequestTimes != "600-900" ||
		p.XHTTPReuseSettings.HMaxReusableSecs != "1800-3000" {
		t.Fatalf("unexpected parsed xhttp proxy: %+v", p)
	}

	update := `{
		"name":"DMIT-US",
		"type":"vless",
		"server":"64.186.2.1",
		"port":443,
		"udp":true,
		"tfo":true,
		"uuid":"30f83189-c00f-4da7-9800-000000000001",
		"tls":true,
		"sni":"sniper-tech.com",
		"network":"xhttp",
		"packetEncoding":"xudp",
		"clientFingerprint":"chrome",
		"realityPublicKey":"pubkey123",
		"realityShortId":"98fa764b",
		"realitySupportX25519Mlkem768":true,
		"xhttpPath":"/updated",
		"xhttpHost":"cdn.example.com",
		"xhttpMode":"stream-one",
		"xhttpNoGrpcHeader":true,
		"xhttpPaddingBytes":"100-200",
		"xhttpReuseSettings":{
			"maxConcurrency":"16-32",
			"maxConnections":"0",
			"cMaxReuseTimes":"10-20",
			"hMaxRequestTimes":"600-900",
			"hMaxReusableSecs":"1800-3000",
			"hKeepAlivePeriod":45
		}
	}`
	if err := UpsertProxy(cfgPath, "DMIT-US", update); err != nil {
		t.Fatalf("UpsertProxy update failed: %v", err)
	}
	raw, _ := os.ReadFile(cfgPath)
	s := string(raw)
	for _, want := range []string{
		"tfo: true",
		"packet-encoding: xudp",
		"support-x25519mlkem768: true",
		"download-settings:",
		"path: /dl",
		"path: /updated",
		"host: cdn.example.com",
		"mode: stream-one",
		"no-grpc-header: true",
		"x-padding-bytes: 100-200",
		"h-keep-alive-period: 45",
	} {
		if !strings.Contains(s, want) {
			t.Fatalf("expected %q in:\n%s", want, s)
		}
	}

	m2, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	p2 := m2.CustomProxies[0]
	if p2.XHTTPHost != "cdn.example.com" || p2.XHTTPMode != "stream-one" ||
		!p2.XHTTPNoGRPCHeader || p2.XHTTPPaddingBytes != "100-200" ||
		p2.XHTTPReuseSettings.HKeepAlivePeriod != 45 ||
		p2.XHTTPReuseSettings.CMaxReuseTimes != "10-20" {
		t.Fatalf("unexpected updated xhttp proxy: %+v", p2)
	}

	// Clearing reuse/optional fields prunes empty reuse-settings and removes cleared flags
	clearJSON := `{
		"name":"DMIT-US",
		"type":"vless",
		"server":"64.186.2.1",
		"port":443,
		"udp":true,
		"tfo":false,
		"uuid":"30f83189-c00f-4da7-9800-000000000001",
		"tls":true,
		"sni":"sniper-tech.com",
		"network":"xhttp",
		"packetEncoding":"",
		"realityPublicKey":"",
		"realityShortId":"",
		"realitySupportX25519Mlkem768":false,
		"xhttpPath":"",
		"xhttpReuseSettings":{}
	}`
	if err := UpsertProxy(cfgPath, "DMIT-US", clearJSON); err != nil {
		t.Fatalf("UpsertProxy clear failed: %v", err)
	}
	raw2, _ := os.ReadFile(cfgPath)
	s2 := string(raw2)
	for _, gone := range []string{"tfo:", "packet-encoding:", "reality-opts:", "reuse-settings:", "no-grpc-header:", "x-padding-bytes:"} {
		if strings.Contains(s2, gone) {
			t.Fatalf("expected %q removed/pruned in:\n%s", gone, s2)
		}
	}
	if !strings.Contains(s2, "download-settings:") {
		t.Fatalf("expected unmanaged download-settings kept in:\n%s", s2)
	}
}

func TestProviderDetourProxyRoundTrip(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	if err := os.WriteFile(cfgPath, []byte("proxy-providers: {}\nrule-providers: {}\n"), 0o600); err != nil {
		t.Fatal(err)
	}

	// ProxyProvider HTTP with proxy detour
	ppHTTP := `{"name":"sub","vehicleType":"http","url":"https://example.com/sub.yaml","path":"./pp/sub.yaml","interval":3600,"proxy":"DIRECT"}`
	if err := UpsertProxyProvider(cfgPath, "", ppHTTP); err != nil {
		t.Fatal(err)
	}
	m1, err := ReadConfigModel(cfgPath)
	if err != nil || len(m1.ProxyProviders) != 1 || m1.ProxyProviders[0].Proxy != "DIRECT" {
		t.Fatalf("expected proxy=DIRECT on proxy-provider, got err=%v pp=%+v", err, m1.ProxyProviders)
	}

	// Clear proxy detour
	ppClear := `{"name":"sub","vehicleType":"http","url":"https://example.com/sub.yaml","path":"./pp/sub.yaml","interval":3600,"proxy":""}`
	if err := UpsertProxyProvider(cfgPath, "sub", ppClear); err != nil {
		t.Fatal(err)
	}
	raw, _ := os.ReadFile(cfgPath)
	if strings.Contains(string(raw), "proxy:") {
		t.Fatalf("expected proxy deleted when cleared:\n%s", string(raw))
	}

	// Switch to file removes proxy
	if err := UpsertProxyProvider(cfgPath, "sub", ppHTTP); err != nil {
		t.Fatal(err)
	}
	ppFile := `{"name":"sub","vehicleType":"file","path":"./pp/sub.yaml","proxy":"ProxyGroup"}`
	if err := UpsertProxyProvider(cfgPath, "sub", ppFile); err != nil {
		t.Fatal(err)
	}
	raw2, _ := os.ReadFile(cfgPath)
	if strings.Contains(string(raw2), "proxy:") {
		t.Fatalf("expected proxy removed for file vehicle:\n%s", string(raw2))
	}

	// RuleProvider HTTP with proxy detour, clear, and switch to file
	rpHTTP := `{"name":"ads","behavior":"domain","format":"mrs","vehicleType":"http","url":"https://example.com/ads.mrs","path":"./rp/ads.mrs","interval":86400,"proxy":"ProxyGroup"}`
	if err := UpsertRuleProvider(cfgPath, "", rpHTTP); err != nil {
		t.Fatal(err)
	}
	rps := ReadRuleProvidersFromConfig(cfgPath)
	if len(rps) != 1 || rps[0].Proxy != "ProxyGroup" {
		t.Fatalf("expected proxy=ProxyGroup on rule-provider, got %+v", rps)
	}

	rpClear := `{"name":"ads","behavior":"domain","format":"mrs","vehicleType":"http","url":"https://example.com/ads.mrs","path":"./rp/ads.mrs","interval":86400,"proxy":""}`
	if err := UpsertRuleProvider(cfgPath, "ads", rpClear); err != nil {
		t.Fatal(err)
	}
	raw3, _ := os.ReadFile(cfgPath)
	if strings.Contains(string(raw3), "proxy:") {
		t.Fatalf("expected rule-provider proxy deleted when cleared:\n%s", string(raw3))
	}

	if err := UpsertRuleProvider(cfgPath, "ads", rpHTTP); err != nil {
		t.Fatal(err)
	}
	rpFile := `{"name":"ads","behavior":"domain","format":"mrs","vehicleType":"file","path":"./rp/ads.mrs","proxy":"ProxyGroup"}`
	if err := UpsertRuleProvider(cfgPath, "ads", rpFile); err != nil {
		t.Fatal(err)
	}
	raw4, _ := os.ReadFile(cfgPath)
	if strings.Contains(string(raw4), "proxy:") {
		t.Fatalf("expected rule-provider proxy removed for file vehicle:\n%s", string(raw4))
	}
}
