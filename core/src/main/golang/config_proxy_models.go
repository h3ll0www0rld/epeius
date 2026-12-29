package main

type XHTTPReuseSettingsJson struct {
	MaxConcurrency   string `json:"maxConcurrency"`
	MaxConnections   string `json:"maxConnections"`
	CMaxReuseTimes   string `json:"cMaxReuseTimes"`
	HMaxRequestTimes string `json:"hMaxRequestTimes"`
	HMaxReusableSecs string `json:"hMaxReusableSecs"`
	HKeepAlivePeriod int    `json:"hKeepAlivePeriod"`
}

type SudokuHTTPMaskJson struct {
	Enable   bool   `json:"enable"`
	Mode     string `json:"mode"`
	TLS      bool   `json:"tls"`
	Host     string `json:"host"`
	PathRoot string `json:"pathRoot"`
}

type SudokuOptionsJson struct {
	Key                string             `json:"key"`
	ServerKey          string             `json:"serverKey"`
	AEADMethod         string             `json:"aeadMethod"`
	PaddingRate        string             `json:"paddingRate"`
	TableType          string             `json:"tableType"`
	CustomTable        string             `json:"customTable"`
	CustomTables       []string           `json:"customTables"`
	Multiplex          string             `json:"multiplex"`
	EnablePureDownlink bool               `json:"enablePureDownlink"`
	UDPMode            string             `json:"udpMode"`
	Conns              int                `json:"conns"`
	HTTPMask           SudokuHTTPMaskJson `json:"httpMask"`
}

type EchOptionsJson struct {
	Enable          bool   `json:"enable"`
	Config          string `json:"config"`
	QueryServerName string `json:"queryServerName"`
}

type NaiveOptionsJson struct {
	Protocol            string         `json:"protocol"`
	UDPOverTCP          bool           `json:"udpOverTcp"`
	UDPOverTCPVersion   int            `json:"udpOverTcpVersion"`
	InsecureConcurrency int            `json:"insecureConcurrency"`
	ExtraHeaders        string         `json:"extraHeaders"`
	IdleTimeout         int            `json:"idleTimeout"`
	TunnelTimeout       int            `json:"tunnelTimeout"`
	CA                  string         `json:"ca"`
	ECH                 EchOptionsJson `json:"ech"`
}

type AnyTLSOptionsJson struct {
	IdleSessionCheckInterval int            `json:"idleSessionCheckInterval"`
	IdleSessionTimeout       int            `json:"idleSessionTimeout"`
	MinIdleSession           int            `json:"minIdleSession"`
	DisableReuse             bool           `json:"disableReuse"`
	ECH                      EchOptionsJson `json:"ech"`
}

type MieruOptionsJson struct {
	PortRange      string `json:"portRange"`
	Transport      string `json:"transport"`
	Multiplexing   string `json:"multiplexing"`
	HandshakeMode  string `json:"handshakeMode"`
	TrafficPattern string `json:"trafficPattern"`
}

type SnellOptionsJson struct {
	Psk      string `json:"psk"`
	UserKey  string `json:"userKey"`
	Version  int    `json:"version"`
	Reuse    bool   `json:"reuse"`
	Mode     string `json:"mode"`
	ObfsMode string `json:"obfsMode"`
	ObfsHost string `json:"obfsHost"`
}

type SshOptionsJson struct {
	PrivateKeyPassphrase string   `json:"privateKeyPassphrase"`
	HostKey              []string `json:"hostKey"`
	HostKeyAlgorithms    []string `json:"hostKeyAlgorithms"`
}

type ShadowQuicOptionsJson struct {
	UDPOverStream        bool   `json:"udpOverStream"`
	ZeroRTT              bool   `json:"zeroRtt"`
	KeepAliveInterval    int    `json:"keepAliveInterval"`
	CongestionController string `json:"congestionController"`
	Up                   string `json:"up"`
	Down                 string `json:"down"`
	CWND                 int    `json:"cwnd"`
	BBRProfile           string `json:"bbrProfile"`
	DisableMTUDiscovery  bool   `json:"disableMtuDiscovery"`
}

type TrustTunnelOptionsJson struct {
	HealthCheck          bool           `json:"healthCheck"`
	Quic                 bool           `json:"quic"`
	CongestionController string         `json:"congestionController"`
	CWND                 int            `json:"cwnd"`
	BBRProfile           string         `json:"bbrProfile"`
	MaxConnections       int            `json:"maxConnections"`
	MinStreams           int            `json:"minStreams"`
	MaxStreams           int            `json:"maxStreams"`
	ECH                  EchOptionsJson `json:"ech"`
}

type MasqueOptionsJson struct {
	IP                   string   `json:"ip"`
	IPv6                 string   `json:"ipv6"`
	URI                  string   `json:"uri"`
	MTU                  int      `json:"mtu"`
	HandshakeTimeout     int      `json:"handshakeTimeout"`
	Network              string   `json:"network"`
	CongestionController string   `json:"congestionController"`
	CWND                 int      `json:"cwnd"`
	BBRProfile           string   `json:"bbrProfile"`
	RemoteDnsResolve     bool     `json:"remoteDnsResolve"`
	Dns                  []string `json:"dns"`
}

type ProxyNodeConfigJson struct {
	Name                      string                 `json:"name"`
	Type                      string                 `json:"type"`
	Server                    string                 `json:"server"`
	Port                      int                    `json:"port"`
	UDP                       bool                   `json:"udp"`
	TFO                       bool                   `json:"tfo"`
	UUID                      string                 `json:"uuid"`
	Password                  string                 `json:"password"`
	Cipher                    string                 `json:"cipher"`
	TLS                       bool                   `json:"tls"`
	SNI                       string                 `json:"sni"`
	SkipCertVerify            bool                   `json:"skipCertVerify"`
	Network                   string                 `json:"network"`
	Flow                      string                 `json:"flow"`
	PacketEncoding            string                 `json:"packetEncoding"`
	Username                  string                 `json:"username"`
	PrivateKey                string                 `json:"privateKey"`
	PublicKey                 string                 `json:"publicKey"`
	ClientFingerprint         string                 `json:"clientFingerprint"`
	ALPN                      []string               `json:"alpn"`
	RealityPublicKey          string                 `json:"realityPublicKey"`
	RealityShortID            string                 `json:"realityShortId"`
	RealitySupportX25519MLKEM bool                   `json:"realitySupportX25519Mlkem768"`
	WSPath                    string                 `json:"wsPath"`
	WSHost                    string                 `json:"wsHost"`
	GRPCServiceName           string                 `json:"grpcServiceName"`
	H2Path                    string                 `json:"h2Path"`
	H2Host                    string                 `json:"h2Host"`
	XHTTPPath                 string                 `json:"xhttpPath"`
	XHTTPHost                 string                 `json:"xhttpHost"`
	XHTTPMode                 string                 `json:"xhttpMode"`
	XHTTPNoGRPCHeader         bool                   `json:"xhttpNoGrpcHeader"`
	XHTTPPaddingBytes         string                 `json:"xhttpPaddingBytes"`
	XHTTPReuseSettings        XHTTPReuseSettingsJson `json:"xhttpReuseSettings"`
	Obfs                      string                 `json:"obfs"`
	ObfsPassword              string                 `json:"obfsPassword"`
	Plugin                    string                 `json:"plugin"`
	PluginOpts                OrderedStringMap       `json:"pluginOpts"`
	Sudoku                    SudokuOptionsJson      `json:"sudoku"`
	Naive                     NaiveOptionsJson       `json:"naive"`
	AnyTLS                    AnyTLSOptionsJson      `json:"anytls"`
	Mieru                     MieruOptionsJson       `json:"mieru"`
	Snell                     SnellOptionsJson       `json:"snell"`
	Ssh                       SshOptionsJson         `json:"ssh"`
	ShadowQuic                ShadowQuicOptionsJson  `json:"shadowquic"`
	TrustTunnel               TrustTunnelOptionsJson `json:"trusttunnel"`
	Masque                    MasqueOptionsJson      `json:"masque"`
}
