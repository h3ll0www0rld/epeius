package com.epeius.app.ui.navigation

import android.net.Uri

object EpeiusRoutes {
    const val DASHBOARD = "dashboard"
    const val PROXIES = "proxies"
    const val ACTIVITY = "activity"
    const val SETTINGS = "settings"

    const val SETTINGS_GENERAL = "settings/general"
    const val SETTINGS_DNS = "settings/dns"
    const val SETTINGS_DNS_POLICY = "settings/dns-policy"
    const val SETTINGS_PROXY_DNS_POLICY = "settings/proxy-dns-policy"
    const val SETTINGS_TUN = "settings/tun"
    const val SETTINGS_SNIFFER = "settings/sniffer"
    const val SETTINGS_PROXIES = "settings/proxies"
    const val SETTINGS_PROXY_PROVIDERS = "settings/proxy-providers"
    const val SETTINGS_PROXY_GROUPS = "settings/proxy-groups"
    const val SETTINGS_HOSTS = "settings/hosts"
    const val SETTINGS_RULES = "settings/rules"
    const val SETTINGS_RULE_PROVIDERS = "settings/rule-providers"
    const val SETTINGS_GEODATA = "settings/geodata"
    const val SETTINGS_PROFILE = "settings/profile"
    const val SETTINGS_NTP = "settings/ntp"
    const val SETTINGS_TLS = "settings/tls"
    const val SETTINGS_EXPERIMENTAL = "settings/experimental"
    const val SETTINGS_APP_PROXY = "settings/app-proxy"

    const val PROXY_NODE_EDITOR = "editor/proxy?name={name}"
    const val PROXY_PROVIDER_EDITOR = "editor/proxy-provider?name={name}"
    const val PROXY_GROUP_EDITOR = "editor/proxy-group?name={name}"
    const val RULE_PROVIDER_EDITOR = "editor/rule-provider?name={name}"

    fun proxyNodeEditor(name: String? = null): String =
        if (name.isNullOrEmpty()) "editor/proxy?name=" else "editor/proxy?name=${Uri.encode(name)}"

    fun proxyProviderEditor(name: String? = null): String =
        if (name.isNullOrEmpty()) "editor/proxy-provider?name=" else "editor/proxy-provider?name=${Uri.encode(name)}"

    fun proxyGroupEditor(name: String? = null): String =
        if (name.isNullOrEmpty()) "editor/proxy-group?name=" else "editor/proxy-group?name=${Uri.encode(name)}"

    fun ruleProviderEditor(name: String? = null): String =
        if (name.isNullOrEmpty()) "editor/rule-provider?name=" else "editor/rule-provider?name=${Uri.encode(name)}"

    val TOP_LEVEL = setOf(DASHBOARD, PROXIES, ACTIVITY, SETTINGS)
}
