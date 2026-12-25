package main

import "strings"

type logEntryItem struct {
	ID        int64  `json:"id"`
	Timestamp string `json:"timestamp"`
	Level     string `json:"level"`
	Payload   string `json:"payload"`
}

func normalizeLogLevel(raw string) string {
	switch strings.ToLower(strings.TrimSpace(raw)) {
	case "debug":
		return "debug"
	case "info":
		return "info"
	case "warn", "warning":
		return "warning"
	case "error":
		return "error"
	case "silent":
		return "silent"
	default:
		return "info"
	}
}

func logLevelRank(raw string) int {
	switch normalizeLogLevel(raw) {
	case "debug":
		return 0
	case "info":
		return 1
	case "warning":
		return 2
	case "error":
		return 3
	case "silent":
		return 4
	default:
		return 1
	}
}

func shouldRecordLog(entryLevel, configuredLevel string) bool {
	return logLevelRank(entryLevel) >= logLevelRank(configuredLevel)
}

func filterLogEntries(entries []logEntryItem, configuredLevel string) []logEntryItem {
	var out []logEntryItem
	for _, e := range entries {
		if shouldRecordLog(e.Level, configuredLevel) {
			out = append(out, e)
		}
	}
	return out
}
