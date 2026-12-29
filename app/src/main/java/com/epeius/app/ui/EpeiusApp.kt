package com.epeius.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.epeius.app.ui.navigation.EpeiusRoutes
import com.epeius.app.ui.screen.activity.ActivityScreen
import com.epeius.app.ui.screen.dashboard.DashboardScreen
import com.epeius.app.ui.screen.proxies.ProxiesScreen
import com.epeius.app.ui.screen.settings.SettingsScreen
import com.epeius.app.ui.screen.settings.sub.AppProxyScreen
import com.epeius.app.ui.screen.settings.sub.DnsConfigScreen
import com.epeius.app.ui.screen.settings.sub.ExperimentalConfigScreen
import com.epeius.app.ui.screen.settings.sub.GeneralConfigScreen
import com.epeius.app.ui.screen.settings.sub.GeoDataConfigScreen
import com.epeius.app.ui.screen.settings.sub.HostsConfigScreen
import com.epeius.app.ui.screen.settings.sub.NtpConfigScreen
import com.epeius.app.ui.screen.settings.sub.ProfileConfigScreen
import com.epeius.app.ui.screen.settings.sub.ProxiesManageScreen
import com.epeius.app.ui.screen.settings.sub.ProxyGroupEditorScreen
import com.epeius.app.ui.screen.settings.sub.ProxyGroupsManageScreen
import com.epeius.app.ui.screen.settings.sub.ProxyNodeEditorScreen
import com.epeius.app.ui.screen.settings.sub.ProxyProviderEditorScreen
import com.epeius.app.ui.screen.settings.sub.ProxyProvidersManageScreen
import com.epeius.app.ui.screen.settings.sub.RuleProviderEditorScreen
import com.epeius.app.ui.screen.settings.sub.RuleProvidersScreen
import com.epeius.app.ui.screen.settings.sub.RulesScreen
import com.epeius.app.ui.screen.settings.sub.SnifferConfigScreen
import com.epeius.app.ui.screen.settings.sub.TlsConfigScreen
import com.epeius.app.ui.screen.settings.sub.TunConfigScreen
import com.epeius.app.ui.screen.settings.sub.dns.DnsPolicyScreen

private data class TopDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TopDestinations = listOf(
    TopDestination(EpeiusRoutes.DASHBOARD, "仪表盘", Icons.Rounded.Dashboard),
    TopDestination(EpeiusRoutes.PROXIES, "策略", Icons.Rounded.Hub),
    TopDestination(EpeiusRoutes.ACTIVITY, "活动", Icons.Rounded.SwapVert),
    TopDestination(EpeiusRoutes.SETTINGS, "设置", Icons.Rounded.Tune)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EpeiusApp(viewModel: EpeiusViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in EpeiusRoutes.TOP_LEVEL

    val navigateTopLevel: (String) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val navContent = remember(navController, viewModel, navigateTopLevel) {
        movableContentOf {
            EpeiusNavHost(
                navController = navController,
                viewModel = viewModel,
                navigateTopLevel = navigateTopLevel
            )
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (showTopLevelNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = NavigationRailDefaults.windowInsets.union(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Start)
                        )
                    ) {
                        TopDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }
                val cutoutSides = if (showTopLevelNav) WindowInsetsSides.End else WindowInsetsSides.Horizontal
                val contentInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout.only(cutoutSides))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(contentInsets)
                        .consumeWindowInsets(contentInsets),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxSize()
                    ) {
                        navContent()
                    }
                }
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showTopLevelNav) {
                        ShortNavigationBar {
                            TopDestinations.forEach { dest ->
                                ShortNavigationBarItem(
                                    selected = currentRoute == dest.route,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = { Icon(dest.icon, contentDescription = null) },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .consumeWindowInsets(innerPadding)
                ) {
                    navContent()
                }
            }
        }
    }
}

@Composable
private fun EpeiusNavHost(
    navController: NavHostController,
    viewModel: EpeiusViewModel,
    navigateTopLevel: (String) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = EpeiusRoutes.DASHBOARD
    ) {
        composable(EpeiusRoutes.DASHBOARD) {
            DashboardScreen(
                viewModel = viewModel,
                onOpenProxies = { navigateTopLevel(EpeiusRoutes.PROXIES) },
                onOpenActivity = { navigateTopLevel(EpeiusRoutes.ACTIVITY) }
            )
        }
        composable(EpeiusRoutes.PROXIES) {
            ProxiesScreen(viewModel = viewModel)
        }
        composable(EpeiusRoutes.ACTIVITY) {
            ActivityScreen(viewModel = viewModel)
        }
        composable(EpeiusRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onNavigate = { navController.navigate(it) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_GENERAL) {
            GeneralConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_DNS) {
            DnsConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenNameserverPolicy = { navController.navigate(EpeiusRoutes.SETTINGS_DNS_POLICY) },
                onOpenProxyNameserverPolicy = { navController.navigate(EpeiusRoutes.SETTINGS_PROXY_DNS_POLICY) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_DNS_POLICY) {
            DnsPolicyScreen(
                viewModel = viewModel,
                isProxyPolicy = false,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_PROXY_DNS_POLICY) {
            DnsPolicyScreen(
                viewModel = viewModel,
                isProxyPolicy = true,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_TUN) {
            TunConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenAppProxy = { navController.navigate(EpeiusRoutes.SETTINGS_APP_PROXY) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_SNIFFER) {
            SnifferConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_PROXIES) {
            ProxiesManageScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(EpeiusRoutes.proxyNodeEditor()) },
                onEdit = { name -> navController.navigate(EpeiusRoutes.proxyNodeEditor(name)) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_PROXY_PROVIDERS) {
            ProxyProvidersManageScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(EpeiusRoutes.proxyProviderEditor()) },
                onEdit = { name -> navController.navigate(EpeiusRoutes.proxyProviderEditor(name)) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_PROXY_GROUPS) {
            ProxyGroupsManageScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(EpeiusRoutes.proxyGroupEditor()) },
                onEdit = { name -> navController.navigate(EpeiusRoutes.proxyGroupEditor(name)) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_HOSTS) {
            HostsConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_RULES) {
            RulesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_RULE_PROVIDERS) {
            RuleProvidersScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(EpeiusRoutes.ruleProviderEditor()) },
                onEdit = { name -> navController.navigate(EpeiusRoutes.ruleProviderEditor(name)) }
            )
        }
        composable(EpeiusRoutes.SETTINGS_GEODATA) {
            GeoDataConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_PROFILE) {
            ProfileConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_NTP) {
            NtpConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_TLS) {
            TlsConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_EXPERIMENTAL) {
            ExperimentalConfigScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(EpeiusRoutes.SETTINGS_APP_PROXY) {
            AppProxyScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = EpeiusRoutes.PROXY_NODE_EDITOR,
            arguments = listOf(navArgument("name") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { entry ->
            val name = entry.arguments?.getString("name").orEmpty().ifBlank { null }
            ProxyNodeEditorScreen(
                viewModel = viewModel,
                existingName = name,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = EpeiusRoutes.PROXY_PROVIDER_EDITOR,
            arguments = listOf(navArgument("name") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { entry ->
            val name = entry.arguments?.getString("name").orEmpty().ifBlank { null }
            ProxyProviderEditorScreen(
                viewModel = viewModel,
                existingName = name,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = EpeiusRoutes.PROXY_GROUP_EDITOR,
            arguments = listOf(navArgument("name") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { entry ->
            val name = entry.arguments?.getString("name").orEmpty().ifBlank { null }
            ProxyGroupEditorScreen(
                viewModel = viewModel,
                existingName = name,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = EpeiusRoutes.RULE_PROVIDER_EDITOR,
            arguments = listOf(navArgument("name") {
                type = NavType.StringType
                defaultValue = ""
            })
        ) { entry ->
            val name = entry.arguments?.getString("name").orEmpty().ifBlank { null }
            RuleProviderEditorScreen(
                viewModel = viewModel,
                existingName = name,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
