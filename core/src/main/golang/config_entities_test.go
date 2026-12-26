package main

import (
	"encoding/json"
	"os"
	"path/filepath"
	"reflect"
	"strings"
	"testing"
)

func TestUpsertProxyMergePreservesUnknownFieldsAndExtendedOpts(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	initial := `# header comment
proxies:
  - name: HK-1
    type: vless
    server: hk.example.com
    port: 443
    uuid: old-uuid
    tls: true
    servername: hk.example.com
    network: ws
    dialer-proxy: relay
    smux:
      enabled: true
    ws-opts:
      path: /old
      max-early-data: 2048
      headers:
        Host: old.example.com
        X-Custom: keep-me
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}

	update := `{
		"name":"HK-1-Renamed",
		"type":"vless",
		"server":"hk2.example.com",
		"port":8443,
		"udp":true,
		"uuid":"new-uuid",
		"tls":true,
		"sni":"cdn.example.com",
		"skipCertVerify":false,
		"network":"ws",
		"clientFingerprint":"chrome",
		"alpn":["h2","http/1.1"],
		"wsPath":"/new",
		"wsHost":"cdn.example.com"
	}`
	if err := UpsertProxy(cfgPath, "HK-1", update); err != nil {
		t.Fatalf("UpsertProxy failed: %v", err)
	}

	raw, _ := os.ReadFile(cfgPath)
	s := string(raw)
	for _, want := range []string{
		"# header comment",
		"dialer-proxy: relay",
		"smux:",
		"max-early-data: 2048",
		"X-Custom: keep-me",
		"client-fingerprint: chrome",
	} {
		if !strings.Contains(s, want) {
			t.Fatalf("expected %q preserved in:\n%s", want, s)
		}
	}

	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatalf("ReadConfigModel failed: %v", err)
	}
	if len(m.CustomProxies) != 1 {
		t.Fatalf("expected 1 proxy, got %d", len(m.CustomProxies))
	}
	p := m.CustomProxies[0]
	if p.Name != "HK-1-Renamed" || p.WSPath != "/new" || p.WSHost != "cdn.example.com" || p.ClientFingerprint != "chrome" {
		t.Fatalf("unexpected merged proxy: %+v", p)
	}
	if !reflect.DeepEqual(p.ALPN, []string{"h2", "http/1.1"}) {
		t.Fatalf("unexpected alpn: %+v", p.ALPN)
	}

	// Test SS plugin round-trip
	ssJSON := `{"name":"SS-1","type":"ss","server":"ss.example.com","port":8388,"udp":true,"cipher":"aes-256-gcm","password":"pw","plugin":"obfs","pluginOpts":{"mode":"http","host":"www.bing.com"}}`
	if err := UpsertProxy(cfgPath, "", ssJSON); err != nil {
		t.Fatalf("UpsertProxy SS failed: %v", err)
	}
	m2, _ := ReadConfigModel(cfgPath)
	if len(m2.CustomProxies) != 2 || m2.CustomProxies[1].Plugin != "obfs" || m2.CustomProxies[1].PluginOpts.Values["mode"] != "http" {
		t.Fatalf("unexpected SS proxy: %+v", m2.CustomProxies)
	}

	// Test Hysteria2 obfs & Reality round-trip
	hyJSON := `{"name":"HY2","type":"hysteria2","server":"hy.example.com","port":443,"udp":true,"password":"pw","sni":"hy.example.com","obfs":"salamander","obfsPassword":"opw"}`
	if err := UpsertProxy(cfgPath, "", hyJSON); err != nil {
		t.Fatalf("UpsertProxy HY2 failed: %v", err)
	}
	m3, _ := ReadConfigModel(cfgPath)
	if m3.CustomProxies[2].Obfs != "salamander" || m3.CustomProxies[2].ObfsPassword != "opw" {
		t.Fatalf("unexpected HY2 proxy: %+v", m3.CustomProxies[2])
	}
}

func TestDeleteProvidersWithAlias(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	raw := `defs:
  pp_map: &pp
    sub_a:
      type: http
      url: https://example.com/a.yaml
    sub_b:
      type: http
      url: https://example.com/b.yaml
  rp_map: &rp
    r_a:
      type: http
      behavior: domain
      url: https://example.com/ra.yaml
    r_b:
      type: http
      behavior: ipcidr
      url: https://example.com/rb.yaml
proxy-providers: *pp
rule-providers: *rp
`
	if err := os.WriteFile(cfgPath, []byte(raw), 0o600); err != nil {
		t.Fatal(err)
	}
	if err := DeleteProxyProvider(cfgPath, "sub_a"); err != nil {
		t.Fatalf("DeleteProxyProvider failed: %v", err)
	}
	if err := DeleteRuleProvider(cfgPath, "r_a"); err != nil {
		t.Fatalf("DeleteRuleProvider failed: %v", err)
	}
	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if len(m.ProxyProviders) != 1 || m.ProxyProviders[0].Name != "sub_b" {
		t.Fatalf("unexpected proxy-providers after alias delete: %+v", m.ProxyProviders)
	}
	rps := ReadRuleProvidersFromConfig(cfgPath)
	if len(rps) != 1 || rps[0].Name != "r_b" {
		t.Fatalf("unexpected rule-providers after alias delete: %+v", rps)
	}
}

func TestReorderEntitiesAndOrderedStringMap(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	raw := `# keep comment
proxies:
  - name: P1
    type: socks5
    server: 1.1.1.1
    port: 1080
    extra: keep1
  - name: P2
    type: socks5
    server: 2.2.2.2
    port: 1080
  - name: P3
    type: socks5
    server: 3.3.3.3
    port: 1080
proxy-groups:
  - name: G1
    type: select
    proxies: [DIRECT]
  - name: G2
    type: select
    proxies: [DIRECT]
proxy-providers:
  sub1:
    type: http
    url: https://example.com/1
  sub2:
    type: http
    url: https://example.com/2
rule-providers:
  rp1:
    type: http
    behavior: domain
    url: https://example.com/r1
  rp2:
    type: http
    behavior: domain
    url: https://example.com/r2
`
	if err := os.WriteFile(cfgPath, []byte(raw), 0o600); err != nil {
		t.Fatal(err)
	}

	if err := ReorderEntities(cfgPath, "proxies", `["P3","P1"]`); err != nil {
		t.Fatal(err)
	}
	if err := ReorderEntities(cfgPath, "proxy-groups", `["G2","G1"]`); err != nil {
		t.Fatal(err)
	}
	if err := ReorderEntities(cfgPath, "proxy-providers", `["sub2","sub1"]`); err != nil {
		t.Fatal(err)
	}
	if err := ReorderEntities(cfgPath, "rule-providers", `["rp2","rp1"]`); err != nil {
		t.Fatal(err)
	}

	after, _ := os.ReadFile(cfgPath)
	if !strings.Contains(string(after), "# keep comment") || !strings.Contains(string(after), "extra: keep1") {
		t.Fatalf("lost comment or extra field after reorder:\n%s", string(after))
	}

	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if m.CustomProxies[0].Name != "P3" || m.CustomProxies[1].Name != "P1" || m.CustomProxies[2].Name != "P2" {
		t.Fatalf("unexpected proxy order: %+v", m.CustomProxies)
	}
	if m.ProxyGroups[0].Name != "G2" || m.ProxyGroups[1].Name != "G1" {
		t.Fatalf("unexpected group order: %+v", m.ProxyGroups)
	}
	if m.ProxyProviders[0].Name != "sub2" || m.ProxyProviders[1].Name != "sub1" {
		t.Fatalf("unexpected provider order: %+v", m.ProxyProviders)
	}
	rps := ReadRuleProvidersFromConfig(cfgPath)
	if rps[0].Name != "rp2" || rps[1].Name != "rp1" {
		t.Fatalf("unexpected rule-provider order: %+v", rps)
	}

	// Verify OrderedStringMap preserves JSON & YAML insertion order
	var hosts OrderedStringMap
	if err := json.Unmarshal([]byte(`{"z.local":"1.1.1.1","a.local":"2.2.2.2","m.local":"3.3.3.3"}`), &hosts); err != nil {
		t.Fatal(err)
	}
	m.Hosts = hosts
	m.Dns.NameserverPolicy = hosts
	payload, _ := json.Marshal(m)
	if err := PatchSettings(cfgPath, string(payload)); err != nil {
		t.Fatal(err)
	}
	m2, _ := ReadConfigModel(cfgPath)
	wantOrder := []string{"z.local", "a.local", "m.local"}
	if !reflect.DeepEqual(m2.Hosts.Order, wantOrder) {
		t.Fatalf("expected hosts order %v, got %v", wantOrder, m2.Hosts.Order)
	}
	if !reflect.DeepEqual(m2.Dns.NameserverPolicy.Order, wantOrder) {
		t.Fatalf("expected nameserver-policy order %v, got %v", wantOrder, m2.Dns.NameserverPolicy.Order)
	}
}
