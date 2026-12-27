//go:build android

package main

type groupItem struct {
	Name     string     `json:"name"`
	Type     string     `json:"type"`
	Selected string     `json:"selected"`
	Icon     string     `json:"icon"`
	Nodes    []nodeItem `json:"nodes"`
}

type nodeItem struct {
	Name     string `json:"name"`
	Protocol string `json:"protocol"`
	DelayMs  *int   `json:"delayMs"`
}

type providerItem struct {
	Name                string     `json:"name"`
	VehicleType         string     `json:"vehicleType"`
	URL                 string                    `json:"url"`
	Path                string                    `json:"path"`
	Proxy               string                    `json:"proxy"`
	Interval            int                       `json:"interval"`
	HealthCheckEnable   bool       `json:"healthCheckEnable"`
	HealthCheckURL      string     `json:"healthCheckUrl"`
	HealthCheckInterval int        `json:"healthCheckInterval"`
	Filter              string                    `json:"filter"`
	ExcludeFilter       string                    `json:"excludeFilter"`
	Override            ProxyProviderOverrideJson `json:"override"`
	NodeCount           int                       `json:"nodeCount"`
	UpdatedAt           string     `json:"updatedAt"`
	Nodes               []nodeItem `json:"nodes"`
}

type ruleItem struct {
	Index     int    `json:"index"`
	Type      string `json:"type"`
	Payload   string `json:"payload"`
	Proxy     string `json:"proxy"`
	NoResolve bool   `json:"noResolve"`
	Raw       string `json:"raw"`
}

type ruleProviderItem struct {
	Name        string `json:"name"`
	Behavior    string `json:"behavior"`
	Format      string `json:"format"`
	VehicleType string `json:"vehicleType"`
	URL         string `json:"url"`
	Path        string `json:"path"`
	Proxy       string `json:"proxy"`
	Interval    int    `json:"interval"`
	RuleCount   int    `json:"ruleCount"`
	UpdatedAt   string `json:"updatedAt"`
}

type snapshotResponse struct {
	Running           bool   `json:"running"`
	UptimeSeconds     int64  `json:"uptimeSeconds"`
	Mode              string `json:"mode"`
	UpSpeedBps        int64  `json:"upSpeedBps"`
	DownSpeedBps      int64  `json:"downSpeedBps"`
	TotalUpBytes      int64  `json:"totalUpBytes"`
	TotalDownBytes    int64  `json:"totalDownBytes"`
	MemoryBytes       uint64 `json:"memoryBytes"`
	ActiveConnections int    `json:"activeConnections"`
}

type offlineProviderStat struct {
	count     int
	updatedAt string
	nodes     []nodeItem
}

type logDeltaResponse struct {
	Epoch    int64          `json:"epoch"`
	LatestID int64          `json:"latestId"`
	Reset    bool           `json:"reset"`
	Entries  []logEntryItem `json:"entries"`
}
