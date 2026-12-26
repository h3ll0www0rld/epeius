package com.epeius.service;

interface IEpeiusService {
    String getCoreVersion();
    String startTunnel();
    void stopTunnel();
    String reloadTunnel(boolean rebuildTun);
    boolean isRunning();

    String getTunnelSnapshotJson();
    String getProxyGroupsJson();
    boolean selectProxy(String groupName, String nodeName);
    String testGroupDelayJson(String groupName);
    int testNodeDelay(String nodeName);
    String getProxyProvidersJson();
    String updateProxyProvider(String name);
    String testProxyProviderDelayJson(String name);
    String getRulesJson();
    String getRuleProvidersJson();
    String updateRuleProvider(String name);
    String getConnectionsJson();
    void closeConnection(String id);
    void closeAllConnections();
    String getLogsJson();
    String getLogsSinceJson(long afterId, long epoch);
    void clearLogs();
    boolean setMode(String mode);

    String readConfigModelJson();
    String patchSettingsJson(String settingsJson, boolean rebuildTun);
    String upsertProxyJson(String oldName, String proxyJson);
    String deleteProxy(String name);
    String upsertProxyProviderJson(String oldName, String providerJson);
    String deleteProxyProvider(String name);
    String upsertProxyGroupJson(String oldName, String groupJson);
    String deleteProxyGroup(String name);
    String saveRulesJson(String rulesJson);
    String upsertRuleProviderJson(String oldName, String providerJson);
    String deleteRuleProvider(String name);
    String reorderEntities(String kind, String namesJson);
    String importRawConfig(String rawYaml);
    String importConfigFile(String stagedPath);
    String exportRawConfig();
    String getConfigMetaJson();
}
