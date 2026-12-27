package main

import (
	"encoding/json"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestYamlNodePreservesCommentsAndAnchors(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")

	initial := `# top comment
mode: rule
mixed-port: 7890
anchors:
  default_hc: &hc
    enable: true
    url: https://www.gstatic.com/generate_204
    interval: 300
dns:
  enable: true # inline comment
  enhanced-mode: fake-ip
  fake-ip-range: 198.18.0.1/16
tun:
  enable: true
  stack: mixed
  mtu: 9000
proxy-providers:
  primary:
    type: http
    url: https://example.com/sub.yaml
    path: ./proxy_providers/primary.yaml
    health-check: *hc
`
	if err := os.WriteFile(cfgPath, []byte(initial), 0o600); err != nil {
		t.Fatal(err)
	}

	model, err := ReadConfigModel(cfgPath)
	if err != nil {
		t.Fatalf("ReadConfigModel failed: %v", err)
	}
	model.Tun.IncludePackages = []string{"com.android.chrome"}
	model.Experimental.QUICGoDisableGSO = true
	model.Ntp.Enable = true
	model.Tls.CustomCertificates = []string{"cert-a"}

	payload, _ := json.Marshal(model)
	if err := PatchSettings(cfgPath, string(payload)); err != nil {
		t.Fatalf("PatchSettings failed: %v", err)
	}

	after, err := os.ReadFile(cfgPath)
	if err != nil {
		t.Fatal(err)
	}
	afterStr := string(after)
	if !strings.Contains(afterStr, "# top comment") {
		t.Fatalf("lost top comment:\n%s", afterStr)
	}
	if !strings.Contains(afterStr, "&hc") || !strings.Contains(afterStr, "*hc") {
		t.Fatalf("lost YAML anchor/alias:\n%s", afterStr)
	}
	if !strings.Contains(afterStr, "include-package") || !strings.Contains(afterStr, "com.android.chrome") {
		t.Fatalf("missing tun.include-package:\n%s", afterStr)
	}
	if !strings.Contains(afterStr, "quic-go-disable-gso: true") {
		t.Fatalf("missing experimental.quic-go-disable-gso:\n%s", afterStr)
	}
	if !strings.Contains(afterStr, "custom-certifactes") {
		t.Fatalf("missing tls.custom-certifactes:\n%s", afterStr)
	}

	// Upsert & delete custom proxy
	proxyJSON := `{"name":"HK-Test","type":"vless","server":"hk.example.com","port":443,"udp":true,"uuid":"1234","tls":true,"sni":"hk.example.com","network":"tcp"}`
	if err := UpsertProxy(cfgPath, "", proxyJSON); err != nil {
		t.Fatalf("UpsertProxy failed: %v", err)
	}
	model2, _ := ReadConfigModel(cfgPath)
	if len(model2.CustomProxies) != 1 || model2.CustomProxies[0].Name != "HK-Test" {
		t.Fatalf("unexpected custom proxies: %+v", model2.CustomProxies)
	}
	if err := DeleteProxy(cfgPath, "HK-Test"); err != nil {
		t.Fatalf("DeleteProxy failed: %v", err)
	}
	model3, _ := ReadConfigModel(cfgPath)
	if len(model3.CustomProxies) != 0 {
		t.Fatalf("expected 0 proxies after delete, got %d", len(model3.CustomProxies))
	}

	// Upsert, rename (preserve comment/anchor), and delete proxy group
	groupJSON := `{"name":"Proxy","type":"select","proxies":["DIRECT","REJECT"],"use":["primary"],"icon":"https://example.com/icon.svg","lazy":true}`
	if err := UpsertProxyGroup(cfgPath, "", groupJSON); err != nil {
		t.Fatalf("UpsertProxyGroup create failed: %v", err)
	}
	model4, err := ReadConfigModel(cfgPath)
	if err != nil || len(model4.ProxyGroups) != 1 || model4.ProxyGroups[0].Name != "Proxy" {
		t.Fatalf("unexpected proxy groups after create: err=%v groups=%+v", err, model4.ProxyGroups)
	}
	if !model4.ProxyGroups[0].Lazy {
		t.Fatalf("expected default lazy=true")
	}

	renameJSON := `{"name":"Auto","type":"url-test","use":["primary"],"url":"https://www.gstatic.com/generate_204","interval":300,"tolerance":50,"lazy":false}`
	if err := UpsertProxyGroup(cfgPath, "Proxy", renameJSON); err != nil {
		t.Fatalf("UpsertProxyGroup rename failed: %v", err)
	}
	model5, _ := ReadConfigModel(cfgPath)
	if len(model5.ProxyGroups) != 1 || model5.ProxyGroups[0].Name != "Auto" || model5.ProxyGroups[0].Type != "url-test" || model5.ProxyGroups[0].Tolerance != 50 || model5.ProxyGroups[0].Lazy {
		t.Fatalf("unexpected proxy groups after rename: %+v", model5.ProxyGroups)
	}
	afterGroup, _ := os.ReadFile(cfgPath)
	afterGroupStr := string(afterGroup)
	if !strings.Contains(afterGroupStr, "# top comment") || !strings.Contains(afterGroupStr, "&hc") || !strings.Contains(afterGroupStr, "*hc") {
		t.Fatalf("lost comments/anchors after UpsertProxyGroup:\n%s", afterGroupStr)
	}

	if err := DeleteProxyGroup(cfgPath, "Auto"); err != nil {
		t.Fatalf("DeleteProxyGroup failed: %v", err)
	}
	model6, _ := ReadConfigModel(cfgPath)
	if len(model6.ProxyGroups) != 0 {
		t.Fatalf("expected 0 proxy groups after delete, got %d", len(model6.ProxyGroups))
	}
}

func TestBuildAndroidRuntimeYaml(t *testing.T) {
	raw := []byte(`mode: rule
tun:
  enable: false
  auto-route: true
  auto-detect-interface: true
  strict-route: true
`)
	out, err := BuildAndroidRuntimeYaml(raw, 42)
	if err != nil {
		t.Fatalf("BuildAndroidRuntimeYaml failed: %v", err)
	}
	s := string(out)
	for _, want := range []string{
		"enable: true",
		"file-descriptor: 42",
		"auto-route: false",
		"auto-detect-interface: false",
		"strict-route: false",
	} {
		if !strings.Contains(s, want) {
			t.Fatalf("expected %q in:\n%s", want, s)
		}
	}
}

func TestReadRulesAndRuleProvidersFromConfig(t *testing.T) {
	dir := t.TempDir()
	cfgPath := filepath.Join(dir, "config.yaml")
	raw := `rule-providers:
  google_domain:
    type: http
    behavior: domain
    format: mrs
    url: https://example.com/google.mrs
    path: ./rules/google.mrs
  cn_ip:
    type: http
    behavior: ipcidr
    format: mrs
    url: https://example.com/cn.mrs
rules:
  - RULE-SET,category-games@cn_domain,DIRECT
  - RULE-SET,private_ip,DIRECT,no-resolve
  - AND,((NETWORK,UDP),(DST-PORT,443)),REJECT
  - MATCH,FINAL
`
	if err := os.WriteFile(cfgPath, []byte(raw), 0o600); err != nil {
		t.Fatal(err)
	}

	rules := ReadRulesFromConfig(cfgPath)
	if len(rules) != 4 {
		t.Fatalf("expected 4 rules, got %d: %+v", len(rules), rules)
	}
	if rules[0].Type != "RULE-SET" || rules[0].Payload != "category-games@cn_domain" || rules[0].Proxy != "DIRECT" || rules[0].NoResolve {
		t.Fatalf("unexpected rule[0]: %+v", rules[0])
	}
	if !rules[1].NoResolve || rules[1].Raw != "RULE-SET,private_ip,DIRECT,no-resolve" {
		t.Fatalf("expected no-resolve and raw on rule[1]: %+v", rules[1])
	}
	if rules[2].Type != "AND" || rules[2].Payload != "((NETWORK,UDP),(DST-PORT,443))" || rules[2].Proxy != "REJECT" {
		t.Fatalf("unexpected rule[2]: %+v", rules[2])
	}
	if rules[3].Type != "MATCH" || rules[3].Payload != "" || rules[3].Proxy != "FINAL" {
		t.Fatalf("unexpected rule[3]: %+v", rules[3])
	}

	rps := ReadRuleProvidersFromConfig(cfgPath)
	if len(rps) != 2 {
		t.Fatalf("expected 2 rule-providers, got %d: %+v", len(rps), rps)
	}
	if rps[0].Name != "google_domain" || rps[0].Format != "mrs" || rps[0].Behavior != "domain" {
		t.Fatalf("unexpected rp[0]: %+v", rps[0])
	}

	// Test SaveRules preserving unrelated comments/anchors
	commentedCfg := filepath.Join(dir, "commented.yaml")
	if err := os.WriteFile(commentedCfg, []byte("# keep me\nanchors:\n  a: &a\n    k: v\nrules:\n  - MATCH,DIRECT\n"), 0o600); err != nil {
		t.Fatal(err)
	}
	if err := SaveRules(commentedCfg, `["DOMAIN-SUFFIX,example.com,PROXY","IP-CIDR,1.1.1.1/32,DIRECT,no-resolve","MATCH,FINAL"]`); err != nil {
		t.Fatalf("SaveRules failed: %v", err)
	}
	saved, _ := os.ReadFile(commentedCfg)
	if !strings.Contains(string(saved), "# keep me") || !strings.Contains(string(saved), "&a") {
		t.Fatalf("SaveRules lost comments/anchors:\n%s", string(saved))
	}
	savedRules := ReadRulesFromConfig(commentedCfg)
	if len(savedRules) != 3 || !savedRules[1].NoResolve || savedRules[0].Payload != "example.com" {
		t.Fatalf("unexpected saved rules: %+v", savedRules)
	}

	// Test UpsertRuleProvider (create http, rename to file, delete)
	if err := UpsertRuleProvider(commentedCfg, "", `{"name":"ads","behavior":"domain","format":"mrs","vehicleType":"http","url":"https://example.com/ads.mrs","path":"./rule_providers/ads.mrs","interval":3600}`); err != nil {
		t.Fatalf("UpsertRuleProvider create failed: %v", err)
	}
	if rps2 := ReadRuleProvidersFromConfig(commentedCfg); len(rps2) != 1 || rps2[0].Name != "ads" || rps2[0].Interval != 3600 {
		t.Fatalf("unexpected rule providers after create: %+v", rps2)
	}
	if err := UpsertRuleProvider(commentedCfg, "ads", `{"name":"local_ads","behavior":"classical","format":"yaml","vehicleType":"file","path":"./rule_providers/local.yaml"}`); err != nil {
		t.Fatalf("UpsertRuleProvider rename failed: %v", err)
	}
	if rps3 := ReadRuleProvidersFromConfig(commentedCfg); len(rps3) != 1 || rps3[0].Name != "local_ads" || rps3[0].VehicleType != "file" || rps3[0].URL != "" {
		t.Fatalf("unexpected rule providers after rename: %+v", rps3)
	}
	if err := DeleteRuleProvider(commentedCfg, "local_ads"); err != nil {
		t.Fatalf("DeleteRuleProvider failed: %v", err)
	}
	if rps4 := ReadRuleProvidersFromConfig(commentedCfg); len(rps4) != 0 {
		t.Fatalf("expected 0 rule providers after delete, got %d", len(rps4))
	}

	offline, err := BuildAndroidOfflineYaml([]byte(`dns:
  enable: true
  nameserver:
    - https://doh.pub/dns-query
tun:
  enable: true
  stack: mixed
proxy-providers:
  MESL:
    type: http
    url: "https://sub.example.com/download/MESL?target=ClashMeta"
proxy-groups:
  - name: Proxy
    type: select
    use: [MESL]
proxies:
  - name: DirectNode
    type: socks5
    server: 127.0.0.1
    port: 1080
rule-providers:
  ads:
    type: http
    behavior: domain
    url: https://example.com/ads.mrs
sub-rules:
  sub1:
    - MATCH,DIRECT
rules:
  - GEOIP,CN,DIRECT
  - MATCH,Proxy
`))
	if err != nil {
		t.Fatalf("BuildAndroidOfflineYaml failed: %v", err)
	}
	offlineStr := string(offline)
	if !strings.Contains(offlineStr, "enable: false") {
		t.Fatalf("expected tun.enable: false in:\n%s", offlineStr)
	}
	for _, stripped := range []string{"dns:", "rules:", "sub-rules:"} {
		if strings.Contains(offlineStr, stripped) {
			t.Fatalf("expected %q stripped from offline yaml:\n%s", stripped, offlineStr)
		}
	}
	for _, kept := range []string{"proxy-providers:", "MESL:", "proxy-groups:", "proxies:", "rule-providers:"} {
		if !strings.Contains(offlineStr, kept) {
			t.Fatalf("expected %q preserved in offline yaml:\n%s", kept, offlineStr)
		}
	}

	minimalCfg := filepath.Join(dir, "minimal_provider.yaml")
	minimalRaw := `proxy-providers:
  MESL:
    type: http
    url: "https://sub.example.com/download/MESL?target=ClashMeta"
`
	if err := os.WriteFile(minimalCfg, []byte(minimalRaw), 0o600); err != nil {
		t.Fatal(err)
	}
	minModel, err := ReadConfigModel(minimalCfg)
	if err != nil {
		t.Fatalf("ReadConfigModel minimal provider failed: %v", err)
	}
	if len(minModel.ProxyProviders) != 1 {
		t.Fatalf("expected 1 proxy provider, got %d", len(minModel.ProxyProviders))
	}
	mp := minModel.ProxyProviders[0]
	if mp.Name != "MESL" || mp.VehicleType != "http" || mp.Path != "" || mp.HealthCheckEnable || mp.Interval != 3600 {
		t.Fatalf("unexpected minimal proxy provider: %+v", mp)
	}
}

func TestLogLevelFiltering(t *testing.T) {
	if shouldRecordLog("DEBUG", "error") || shouldRecordLog("INFO", "error") || shouldRecordLog("WARNING", "error") {
		t.Fatalf("expected DEBUG/INFO/WARNING to be filtered out at error level")
	}
	if !shouldRecordLog("ERROR", "error") {
		t.Fatalf("expected ERROR to pass at error level")
	}

	for _, lvl := range []string{"DEBUG", "INFO", "WARNING", "ERROR"} {
		if shouldRecordLog(lvl, "silent") {
			t.Fatalf("expected %s to be filtered out at silent level", lvl)
		}
		if !shouldRecordLog(lvl, "debug") {
			t.Fatalf("expected %s to pass at debug level", lvl)
		}
	}

	if !shouldRecordLog("WARN", "warning") || !shouldRecordLog("WARNING", "warning") || !shouldRecordLog("ERROR", "warning") {
		t.Fatalf("expected WARN/WARNING/ERROR to pass at warning level")
	}
	if shouldRecordLog("INFO", "warning") || shouldRecordLog("DEBUG", "warning") {
		t.Fatalf("expected INFO/DEBUG to be filtered out at warning level")
	}

	if shouldRecordLog("DEBUG", "unknown-level") || !shouldRecordLog("INFO", "unknown-level") {
		t.Fatalf("expected unknown level to fall back to info")
	}

	entries := []logEntryItem{
		{ID: 1, Level: "DEBUG", Payload: "d"},
		{ID: 2, Level: "INFO", Payload: "i"},
		{ID: 3, Level: "WARNING", Payload: "w"},
		{ID: 4, Level: "ERROR", Payload: "e"},
	}
	errOnly := filterLogEntries(entries, "error")
	if len(errOnly) != 1 || errOnly[0].ID != 4 || errOnly[0].Level != "ERROR" {
		t.Fatalf("unexpected error-filtered logs: %+v", errOnly)
	}
	silentLogs := filterLogEntries(entries, "silent")
	if len(silentLogs) != 0 {
		t.Fatalf("expected 0 logs at silent level, got %+v", silentLogs)
	}
}
