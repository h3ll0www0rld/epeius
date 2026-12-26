package main

type ConfigModelJson struct {
	General        GeneralSettingsJson    `json:"general"`
	Dns            DnsSettingsJson        `json:"dns"`
	Tun            TunSettingsJson        `json:"tun"`
	Sniffer        SnifferSettingsJson    `json:"sniffer"`
	Hosts          OrderedStringMap       `json:"hosts"`
	GeoData        GeoDataSettingsJson    `json:"geodata"`
	Profile        ProfileSettingsJson    `json:"profile"`
	Ntp            NtpSettingsJson        `json:"ntp"`
	Tls            TlsSettingsJson        `json:"tls"`
	Experimental   ExperimentalJson       `json:"experimental"`
	CustomProxies  []ProxyNodeConfigJson  `json:"customProxies"`
	ProxyProviders []ProxyProviderJson    `json:"proxyProviders"`
	ProxyGroups    []ProxyGroupConfigJson `json:"proxyGroups"`
}

type GeneralSettingsJson struct {
	Mode                    string   `json:"mode"`
	LogLevel                string   `json:"logLevel"`
	Port                    int      `json:"port"`
	SocksPort               int      `json:"socksPort"`
	MixedPort               int      `json:"mixedPort"`
	AllowLan                bool     `json:"allowLan"`
	BindAddress             string   `json:"bindAddress"`
	LanAllowedIps           []string `json:"lanAllowedIps"`
	LanDisallowedIps        []string `json:"lanDisallowedIps"`
	InboundTfo              bool     `json:"inboundTfo"`
	InboundMptcp            bool     `json:"inboundMptcp"`
	IPv6                    bool     `json:"ipv6"`
	TCPConcurrent           bool     `json:"tcpConcurrent"`
	UnifiedDelay            bool     `json:"unifiedDelay"`
	FindProcessMode         string   `json:"findProcessMode"`
	GlobalClientFingerprint string   `json:"globalClientFingerprint"`
	GlobalUa                string   `json:"globalUa"`
	EtagSupport             bool     `json:"etagSupport"`
	KeepAliveIdle           int      `json:"keepAliveIdle"`
	KeepAliveInterval       int      `json:"keepAliveInterval"`
	DisableKeepAlive        bool     `json:"disableKeepAlive"`
	InterfaceName           string   `json:"interfaceName"`
	RoutingMark             int      `json:"routingMark"`
}

type FallbackFilterJson struct {
	GeoIP     bool     `json:"geoip"`
	GeoIPCode string   `json:"geoipCode"`
	IPCIDR    []string `json:"ipcidr"`
	Domain    []string `json:"domain"`
	GeoSite   []string `json:"geosite"`
}

type DnsSettingsJson struct {
	Enable                       bool               `json:"enable"`
	Listen                       string             `json:"listen"`
	PreferH3                     bool               `json:"preferH3"`
	IPv6                         bool               `json:"ipv6"`
	IPv6Timeout                  int                `json:"ipv6Timeout"`
	UseHosts                     bool               `json:"useHosts"`
	UseSystemHosts               bool               `json:"useSystemHosts"`
	RespectRules                 bool               `json:"respectRules"`
	EnhancedMode                 string             `json:"enhancedMode"`
	FakeIPRange                  string             `json:"fakeIpRange"`
	FakeIPRange6                 string             `json:"fakeIpRange6"`
	FakeIPFilterMode             string             `json:"fakeIpFilterMode"`
	FakeIPFilter                 []string           `json:"fakeIpFilter"`
	FakeIPTTL                    int                `json:"fakeIpTtl"`
	FakeIPDisableMapping         bool               `json:"fakeIpDisableMapping"`
	CacheAlgorithm               string             `json:"cacheAlgorithm"`
	CacheMaxSize                 int                `json:"cacheMaxSize"`
	DefaultNameserver            []string           `json:"defaultNameserver"`
	Nameserver                   []string           `json:"nameserver"`
	ProxyServerNameserver        []string           `json:"proxyServerNameserver"`
	ProxyServerNameserverPolicy  OrderedStringMap   `json:"proxyServerNameserverPolicy"`
	DirectNameserver             []string           `json:"directNameserver"`
	DirectNameserverFollowPolicy bool               `json:"directNameserverFollowPolicy"`
	Fallback                     []string           `json:"fallback"`
	FallbackLazyQuery            bool               `json:"fallbackLazyQuery"`
	FallbackFilter               FallbackFilterJson `json:"fallbackFilter"`
	NameserverPolicy             OrderedStringMap   `json:"nameserverPolicy"`
}

type TunSettingsJson struct {
	Enable                 bool     `json:"enable"`
	Device                 string   `json:"device"`
	Stack                  string   `json:"stack"`
	DNSMode                string   `json:"dnsMode"`
	MTU                    int      `json:"mtu"`
	Inet6Address           []string `json:"inet6Address"`
	DNSHijack              []string `json:"dnsHijack"`
	AutoRoute              bool     `json:"autoRoute"`
	AutoDetectInterface    bool     `json:"autoDetectInterface"`
	StrictRoute            bool     `json:"strictRoute"`
	GSO                    bool     `json:"gso"`
	GSOMaxSize             int      `json:"gsoMaxSize"`
	EndpointIndependentNat bool     `json:"endpointIndependentNat"`
	UDPTimeout             int      `json:"udpTimeout"`
	ICMPTimeout            int      `json:"icmpTimeout"`
	DisableICMPForwarding  bool     `json:"disableIcmpForwarding"`
	CongestionController   string   `json:"congestionController"`
	RouteAddress           []string `json:"routeAddress"`
	RouteExcludeAddress    []string `json:"routeExcludeAddress"`
	IncludePackages        []string `json:"includePackages"`
	ExcludePackages        []string `json:"excludePackages"`
}

type SnifferSettingsJson struct {
	Enable              bool     `json:"enable"`
	ForceDNSMapping     bool     `json:"forceDnsMapping"`
	ParsePureIP         bool     `json:"parsePureIp"`
	OverrideDestination bool     `json:"overrideDestination"`
	HTTPPorts           []string `json:"httpPorts"`
	HTTPOverrideDest    bool     `json:"httpOverrideDest"`
	TLSPorts            []string `json:"tlsPorts"`
	QUICPorts           []string `json:"quicPorts"`
	ForceDomain         []string `json:"forceDomain"`
	SkipDomain          []string `json:"skipDomain"`
	SkipSrcAddress      []string `json:"skipSrcAddress"`
	SkipDstAddress      []string `json:"skipDstAddress"`
}

type GeoDataSettingsJson struct {
	GeodataMode       bool   `json:"geodataMode"`
	GeodataLoader     string `json:"geodataLoader"`
	GeositeMatcher    string `json:"geositeMatcher"`
	GeoAutoUpdate     bool   `json:"geoAutoUpdate"`
	GeoUpdateInterval int    `json:"geoUpdateInterval"`
	GeoIPUrl          string `json:"geoipUrl"`
	GeoSiteUrl        string `json:"geositeUrl"`
	MMDBUrl           string `json:"mmdbUrl"`
	ASNUrl            string `json:"asnUrl"`
}

type ProfileSettingsJson struct {
	StoreSelected bool `json:"storeSelected"`
	StoreFakeIP   bool `json:"storeFakeIp"`
}

type NtpSettingsJson struct {
	Enable        bool   `json:"enable"`
	Server        string `json:"server"`
	Port          int    `json:"port"`
	Interval      int    `json:"interval"`
	DialerProxy   string `json:"dialerProxy"`
	WriteToSystem bool   `json:"writeToSystem"`
}

type TlsSettingsJson struct {
	Certificate        string   `json:"certificate"`
	PrivateKey         string   `json:"privateKey"`
	ClientAuthType     string   `json:"clientAuthType"`
	ClientAuthCert     string   `json:"clientAuthCert"`
	EchKey             string   `json:"echKey"`
	CustomCertificates []string `json:"customCertificates"`
}

type ExperimentalJson struct {
	QUICGoDisableGSO  bool     `json:"quicGoDisableGso"`
	QUICGoDisableECN  bool     `json:"quicGoDisableEcn"`
	DialerIP4PConvert bool     `json:"dialerIp4pConvert"`
	Fingerprints      []string `json:"fingerprints"`
}

type ProxyNodeConfigJson struct {
	Name              string           `json:"name"`
	Type              string           `json:"type"`
	Server            string           `json:"server"`
	Port              int              `json:"port"`
	UDP               bool             `json:"udp"`
	UUID              string           `json:"uuid"`
	Password          string           `json:"password"`
	Cipher            string           `json:"cipher"`
	TLS               bool             `json:"tls"`
	SNI               string           `json:"sni"`
	SkipCertVerify    bool             `json:"skipCertVerify"`
	Network           string           `json:"network"`
	Flow              string           `json:"flow"`
	Username          string           `json:"username"`
	PrivateKey        string           `json:"privateKey"`
	PublicKey         string           `json:"publicKey"`
	ClientFingerprint string           `json:"clientFingerprint"`
	ALPN              []string         `json:"alpn"`
	RealityPublicKey  string           `json:"realityPublicKey"`
	RealityShortID    string           `json:"realityShortId"`
	WSPath            string           `json:"wsPath"`
	WSHost            string           `json:"wsHost"`
	GRPCServiceName   string           `json:"grpcServiceName"`
	H2Path            string           `json:"h2Path"`
	H2Host            string           `json:"h2Host"`
	Obfs              string           `json:"obfs"`
	ObfsPassword      string           `json:"obfsPassword"`
	Plugin            string           `json:"plugin"`
	PluginOpts        OrderedStringMap `json:"pluginOpts"`
}

type ProxyNameReplaceJson struct {
	Pattern string `json:"pattern"`
	Target  string `json:"target"`
}

type ProxyProviderOverrideJson struct {
	TFO              *bool                  `json:"tfo,omitempty"`
	UDP              *bool                  `json:"udp,omitempty"`
	UDPOverTCP       *bool                  `json:"udpOverTcp,omitempty"`
	SkipCertVerify   *bool                  `json:"skipCertVerify,omitempty"`
	NameCertVerify   string                 `json:"nameCertVerify"`
	DialerProxy      string                 `json:"dialerProxy"`
	IPVersion        string                 `json:"ipVersion"`
	Up               string                 `json:"up"`
	Down             string                 `json:"down"`
	AdditionalPrefix string                 `json:"additionalPrefix"`
	AdditionalSuffix string                 `json:"additionalSuffix"`
	ProxyName        []ProxyNameReplaceJson `json:"proxyName"`
	OverrideExpr     []string               `json:"overrideExpr"`
}

type ProxyProviderJson struct {
	Name                string                    `json:"name"`
	VehicleType         string                    `json:"vehicleType"`
	URL                 string                    `json:"url"`
	Path                string                    `json:"path"`
	Interval            int                       `json:"interval"`
	HealthCheckEnable   bool                      `json:"healthCheckEnable"`
	HealthCheckURL      string                    `json:"healthCheckUrl"`
	HealthCheckInterval int                       `json:"healthCheckInterval"`
	Filter              string                    `json:"filter"`
	ExcludeFilter       string                    `json:"excludeFilter"`
	Override            ProxyProviderOverrideJson `json:"override"`
}

type ProxyGroupConfigJson struct {
	Name                string   `json:"name"`
	Type                string   `json:"type"`
	Proxies             []string `json:"proxies"`
	Use                 []string `json:"use"`
	Icon                string   `json:"icon"`
	Hidden              bool     `json:"hidden"`
	DisableUDP          bool     `json:"disableUdp"`
	EmptyFallback       string   `json:"emptyFallback"`
	IncludeAll          bool     `json:"includeAll"`
	IncludeAllProxies   bool     `json:"includeAllProxies"`
	IncludeAllProviders bool     `json:"includeAllProviders"`
	Filter              string   `json:"filter"`
	ExcludeFilter       string   `json:"excludeFilter"`
	ExcludeType         string   `json:"excludeType"`
	URL                 string   `json:"url"`
	Interval            int      `json:"interval"`
	Timeout             int      `json:"timeout"`
	Lazy                bool     `json:"lazy"`
	ExpectedStatus      string   `json:"expectedStatus"`
	MaxFailedTimes      int      `json:"maxFailedTimes"`
	Tolerance           int      `json:"tolerance"`
	DefaultSelected     string   `json:"defaultSelected"`
	Strategy            string   `json:"strategy"`
	HashKey             string   `json:"hashKey"`
}

type RuleConfigItem struct {
	Index     int    `json:"index"`
	Type      string `json:"type"`
	Payload   string `json:"payload"`
	Proxy     string `json:"proxy"`
	NoResolve bool   `json:"noResolve"`
	Raw       string `json:"raw"`
}

type RuleProviderConfigItem struct {
	Name        string `json:"name"`
	Behavior    string `json:"behavior"`
	Format      string `json:"format"`
	VehicleType string `json:"vehicleType"`
	URL         string `json:"url"`
	Path        string `json:"path"`
	Interval    int    `json:"interval"`
}

type TunBootConfig struct {
	Enable          bool     `json:"enable"`
	Stack           string   `json:"stack"`
	MTU             int      `json:"mtu"`
	Inet4Address    string   `json:"inet4Address"`
	Inet6Address    []string `json:"inet6Address"`
	IPv6            bool     `json:"ipv6"`
	DNSHijack       []string `json:"dnsHijack"`
	IncludePackages []string `json:"includePackages"`
	ExcludePackages []string `json:"excludePackages"`
}

func defaultConfigModel() ConfigModelJson {
	return ConfigModelJson{
		General: GeneralSettingsJson{
			Mode:              "rule",
			LogLevel:          "info",
			MixedPort:         7890,
			BindAddress:       "*",
			LanAllowedIps:     []string{"0.0.0.0/0", "::/0"},
			IPv6:              true,
			FindProcessMode:   "strict",
			EtagSupport:       true,
			KeepAliveIdle:     600,
			KeepAliveInterval: 30,
		},
		Dns: DnsSettingsJson{
			UseHosts:                    true,
			UseSystemHosts:              true,
			IPv6Timeout:                 100,
			EnhancedMode:                "fake-ip",
			FakeIPRange:                 "198.18.0.1/16",
			FakeIPFilterMode:            "blacklist",
			FakeIPTTL:                   1,
			CacheAlgorithm:              "lru",
			CacheMaxSize:                4096,
			DefaultNameserver:           []string{},
			Nameserver:                  []string{},
			Fallback:                    []string{},
			FakeIPFilter:                []string{},
			ProxyServerNameserver:       []string{},
			ProxyServerNameserverPolicy: NewOrderedStringMap(),
			DirectNameserver:            []string{},
			NameserverPolicy:            NewOrderedStringMap(),
			FallbackFilter: FallbackFilterJson{
				GeoIP:     true,
				GeoIPCode: "CN",
				IPCIDR:    []string{},
				Domain:    []string{},
				GeoSite:   []string{},
			},
		},
		Tun: TunSettingsJson{
			Enable:              true,
			Stack:               "mixed",
			MTU:                 9000,
			Inet6Address:        []string{"fdfe:dcba:9876::1/126"},
			DNSHijack:           []string{"0.0.0.0:53"},
			AutoRoute:           true,
			AutoDetectInterface: true,
			GSOMaxSize:          65536,
			UDPTimeout:          300,
			ICMPTimeout:         30,
			RouteAddress:        []string{},
			RouteExcludeAddress: []string{},
			IncludePackages:     []string{},
			ExcludePackages:     []string{},
		},
		Sniffer: SnifferSettingsJson{
			ForceDNSMapping:     true,
			ParsePureIP:         true,
			OverrideDestination: true,
			HTTPPorts:           []string{},
			HTTPOverrideDest:    true,
			TLSPorts:            []string{},
			QUICPorts:           []string{},
			ForceDomain:         []string{},
			SkipDomain:          []string{},
			SkipSrcAddress:      []string{},
			SkipDstAddress:      []string{},
		},
		Hosts: NewOrderedStringMap(),
		GeoData: GeoDataSettingsJson{
			GeodataLoader:     "memconservative",
			GeositeMatcher:    "succinct",
			GeoUpdateInterval: 24,
			GeoIPUrl:          "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip.dat",
			GeoSiteUrl:        "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geosite.dat",
			MMDBUrl:           "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/geoip.metadb",
			ASNUrl:            "https://github.com/MetaCubeX/meta-rules-dat/releases/download/latest/GeoLite2-ASN.mmdb",
		},
		Profile: ProfileSettingsJson{
			StoreSelected: true,
		},
		Ntp: NtpSettingsJson{
			Server:   "time.apple.com",
			Port:     123,
			Interval: 30,
		},
		Tls: TlsSettingsJson{
			CustomCertificates: []string{},
		},
		Experimental: ExperimentalJson{
			QUICGoDisableECN: true,
			Fingerprints:     []string{},
		},
		CustomProxies:  []ProxyNodeConfigJson{},
		ProxyProviders: []ProxyProviderJson{},
		ProxyGroups:    []ProxyGroupConfigJson{},
	}
}
