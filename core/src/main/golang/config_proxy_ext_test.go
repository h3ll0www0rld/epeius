package main

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestSudokuV1LegacyReadAndRoundTrip(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	initial := `proxies:
  - name: SU-V1
    type: sudoku
    server: su.example.com
    port: 443
    key: client-priv-key
    aead-method: chacha20-poly1305
    padding-rate: 0.25
    table-type: up_ascii_down_entropy
    custom-table: xpxvvpvv
    custom-tables:
      - xpxvvpvv
      - vxpvxvvp
    http-mask: true
    http-mask-mode: stream
    http-mask-tls: true
    http-mask-host: cdn.example.com
    path-root: aabbcc
    http-mask-multiplex: auto
    dialer-proxy: RELAY
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}

	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatalf("ReadConfigModel failed: %v", err)
	}
	s := m.CustomProxies[0].Sudoku
	if s.Key != "client-priv-key" || s.PaddingRate != "0.25" ||
		s.TableType != "up_ascii_down_entropy" || s.Multiplex != "auto" ||
		!s.EnablePureDownlink || !s.HTTPMask.Enable || s.HTTPMask.Mode != "stream" ||
		!s.HTTPMask.TLS || s.HTTPMask.Host != "cdn.example.com" || s.HTTPMask.PathRoot != "aabbcc" ||
		len(s.CustomTables) != 2 {
		t.Fatalf("unexpected parsed sudoku v1: %+v", s)
	}

	update := `{
		"name":"SU-V1","type":"sudoku","server":"su.example.com","port":443,"udp":true,
		"sudoku":{
			"key":"client-priv-key","aeadMethod":"aes-128-gcm","paddingRate":"0.4",
			"tableType":"prefer_entropy","customTable":"xpxvvpvv",
			"customTables":["xpxvvpvv"],"multiplex":"on","enablePureDownlink":false,
			"udpMode":"force","conns":4,
			"httpMask":{"enable":true,"mode":"poll","tls":true,"host":"h.example.com","pathRoot":"xyz"}
		}
	}`
	if err := UpsertProxy(cfgPath, "SU-V1", update); err != nil {
		t.Fatal(err)
	}
	raw, _ := os.ReadFile(cfgPath)
	out := string(raw)
	for _, want := range []string{
		"aead-method: aes-128-gcm",
		"padding-rate: 0.4",
		"table-type: prefer_entropy",
		"multiplex: on",
		"enable-pure-downlink: false",
		"httpmask:",
		"mode: poll",
		"path-root: xyz",
		"dialer-proxy: RELAY",
	} {
		if !strings.Contains(out, want) {
			t.Fatalf("expected %q in:\n%s", want, out)
		}
	}
	for _, gone := range []string{
		"http-mask:", "http-mask-mode:", "http-mask-tls:", "http-mask-host:",
		"http-mask-multiplex:", "server-key:", "udp-mode:", "conns:",
	} {
		if strings.Contains(out, gone) {
			t.Fatalf("expected %q removed in:\n%s", gone, out)
		}
	}
	mFalse, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if mFalse.CustomProxies[0].Sudoku.EnablePureDownlink {
		t.Fatalf("expected enable-pure-downlink=false round-trip, got true")
	}

	// Setting enablePureDownlink=true removes explicit key; reading back defaults to true.
	updateTrue := strings.Replace(update, `"enablePureDownlink":false`, `"enablePureDownlink":true`, 1)
	if err := UpsertProxy(cfgPath, "SU-V1", updateTrue); err != nil {
		t.Fatal(err)
	}
	rawTrue, _ := os.ReadFile(cfgPath)
	if strings.Contains(string(rawTrue), "enable-pure-downlink:") {
		t.Fatalf("expected enable-pure-downlink omitted when true:\n%s", string(rawTrue))
	}
	mTrue, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if !mTrue.CustomProxies[0].Sudoku.EnablePureDownlink {
		t.Fatalf("expected omitted enable-pure-downlink to read back as true")
	}
}

func TestSudokuV2TsudokuAndModeSwitching(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	// Start with v1 containing v1-only options + legacy httpmask fields
	initial := `proxies:
  - name: SU
    type: sudoku
    server: ts.example.com
    port: 443
    key: user-priv
    aead-method: chacha20-poly1305
    table-type: up_ascii_down_entropy
    custom-table: xpxvvpvv
    custom-tables: [xpxvvpvv]
    multiplex: on
    enable-pure-downlink: true
    httpmask:
      disable: false
      mode: stream
      tls: true
      host: mask.example.com
      path-root: pref
      multiplex: auto
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}

	// Switch to v2 (tsudoku) with httpmask enabled
	toV2 := `{
		"name":"SU","type":"sudoku","server":"ts.example.com","port":443,"udp":true,
		"sudoku":{
			"key":"user-priv","serverKey":"srv-pub","paddingRate":"0.5",
			"tableType":"up_ascii_down_entropy","udpMode":"force","conns":3,
			"httpMask":{"enable":true,"mode":"stream","tls":true,"host":"mask.example.com","pathRoot":"pref"}
		}
	}`
	if err := UpsertProxy(cfgPath, "SU", toV2); err != nil {
		t.Fatal(err)
	}
	raw, _ := os.ReadFile(cfgPath)
	out := string(raw)
	for _, want := range []string{"server-key: srv-pub", "udp-mode: force", "conns: 3", "padding-rate: 0.5", "tls: true", "host: mask.example.com"} {
		if !strings.Contains(out, want) {
			t.Fatalf("expected %q in:\n%s", want, out)
		}
	}
	for _, gone := range []string{"aead-method:", "custom-table:", "custom-tables:", "enable-pure-downlink:", "table-type:", "\n      mode:", "path-root:", "multiplex:"} {
		if strings.Contains(out, gone) {
			t.Fatalf("expected v1 field %q stripped in v2:\n%s", gone, out)
		}
	}

	// Disable httpmask in v2 -> httpmask section pruned
	v2NoMask := `{
		"name":"SU","type":"sudoku","server":"ts.example.com","port":443,"udp":true,
		"sudoku":{
			"key":"user-priv","serverKey":"srv-pub","tableType":"prefer_entropy",
			"udpMode":"on","conns":2,"httpMask":{"enable":false}
		}
	}`
	if err := UpsertProxy(cfgPath, "SU", v2NoMask); err != nil {
		t.Fatal(err)
	}
	raw2, _ := os.ReadFile(cfgPath)
	out2 := string(raw2)
	if strings.Contains(out2, "httpmask:") {
		t.Fatalf("expected empty httpmask pruned in v2:\n%s", out2)
	}
	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	if m.CustomProxies[0].Sudoku.HTTPMask.Enable {
		t.Fatalf("expected v2 omitted httpmask to default to disabled, got %+v", m.CustomProxies[0].Sudoku)
	}

	// Switch back to v1 -> strips server-key, udp-mode, conns
	backV1 := `{
		"name":"SU","type":"sudoku","server":"ts.example.com","port":443,"udp":true,
		"sudoku":{"key":"user-priv","serverKey":"","httpMask":{"enable":true}}
	}`
	if err := UpsertProxy(cfgPath, "SU", backV1); err != nil {
		t.Fatal(err)
	}
	raw3, _ := os.ReadFile(cfgPath)
	out3 := string(raw3)
	for _, gone := range []string{"server-key:", "udp-mode:", "conns:"} {
		if strings.Contains(out3, gone) {
			t.Fatalf("expected v2 field %q stripped in v1:\n%s", gone, out3)
		}
	}
}

func TestNaiveRoundTripAndHttpModeCleanup(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	initial := `proxies:
  - name: NV
    type: naive
    server: proxy.example.com
    port: 443
    username: alice
    password: secret
    protocol: quic
    sni: cdn.example.com
    udp: true
    udp-over-tcp: true
    udp-over-tcp-version: 2
    insecure-concurrency: 2
    idle-timeout: 600
    tunnel-timeout: 1800
    extra-headers: "X-Test: 1"
    ca: "PEM-DATA"
    ech-opts:
      enable: true
      config: "BASE64ECH"
      query-server-name: ech.example.com
    ip-version: dual
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}
	m, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	nv := m.CustomProxies[0]
	if nv.Type != "naive" || nv.Username != "alice" || nv.SNI != "cdn.example.com" ||
		nv.Naive.Protocol != "quic" || !nv.Naive.UDPOverTCP || nv.Naive.UDPOverTCPVersion != 2 ||
		nv.Naive.InsecureConcurrency != 2 || nv.Naive.IdleTimeout != 600 ||
		nv.Naive.TunnelTimeout != 1800 || nv.Naive.CA != "PEM-DATA" ||
		!nv.Naive.ECH.Enable || nv.Naive.ECH.Config != "BASE64ECH" ||
		nv.Naive.ECH.QueryServerName != "ech.example.com" {
		t.Fatalf("unexpected parsed naive node: %+v", nv)
	}

	// Switch to http -> strips sni, ca, ech-opts; preserves ip-version
	toHTTP := `{
		"name":"NV","type":"naive","server":"proxy.example.com","port":80,"udp":false,
		"username":"alice","password":"secret","sni":"cdn.example.com",
		"naive":{
			"protocol":"http","udpOverTcp":false,"udpOverTcpVersion":2,
			"ca":"PEM-DATA","ech":{"enable":true,"config":"BASE64ECH"}
		}
	}`
	if err := UpsertProxy(cfgPath, "NV", toHTTP); err != nil {
		t.Fatal(err)
	}
	raw, _ := os.ReadFile(cfgPath)
	out := string(raw)
	if !strings.Contains(out, "protocol: http") || !strings.Contains(out, "ip-version: dual") {
		t.Fatalf("expected protocol http and unknown ip-version preserved:\n%s", out)
	}
	for _, gone := range []string{"sni:", "ca:", "ech-opts:", "udp-over-tcp:", "udp-over-tcp-version:"} {
		if strings.Contains(out, gone) {
			t.Fatalf("expected %q stripped in http mode:\n%s", gone, out)
		}
	}
}
