package com.example.appblocker.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.appblocker.data.InstalledApps
import com.example.appblocker.ui.screens.AppListScreen
import com.example.appblocker.ui.screens.NewRuleScreen
import com.example.appblocker.ui.screens.RuleDetailScreen
import com.example.appblocker.ui.screens.RulesScreen

object Routes {
    const val APPS = "apps"
    const val RULES = "rules"
    const val NEW_RULE = "new_rule/{packageName}"
    const val RULE_DETAIL = "rule/{ruleId}"

    fun newRule(packageName: String) = "new_rule/$packageName"
    fun ruleDetail(ruleId: String) = "rule/$ruleId"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBlockerApp(
    pendingRuleId: String?,
    onPendingRuleHandled: () -> Unit,
    viewModel: AppBlockerViewModel = viewModel()
) {
    val navController = rememberNavController()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    LaunchedEffect(pendingRuleId) {
        val ruleId = pendingRuleId ?: return@LaunchedEffect
        navController.navigate(Routes.ruleDetail(ruleId)) {
            popUpTo(Routes.APPS)
        }
        onPendingRuleHandled()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = currentRoute == Routes.APPS || currentRoute == Routes.RULES

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentRoute) {
                            Routes.APPS -> "Applications"
                            Routes.RULES -> "Mes règles"
                            Routes.NEW_RULE -> "Nouvelle règle"
                            else -> "Règle"
                        }
                    )
                },
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (isTopLevel) {
                BottomBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.APPS,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.APPS) {
                AppListScreen(
                    apps = apps,
                    rules = rules,
                    isLoading = appsLoading,
                    onAppClick = { app ->
                        val existing = rules.firstOrNull { it.packageName == app.packageName }
                        if (existing != null) {
                            navController.navigate(Routes.ruleDetail(existing.id))
                        } else {
                            navController.navigate(Routes.newRule(app.packageName))
                        }
                    }
                )
            }

            composable(Routes.RULES) {
                RulesScreen(
                    rules = rules,
                    onRuleClick = { navController.navigate(Routes.ruleDetail(it.id)) }
                )
            }

            composable(Routes.NEW_RULE) { entry ->
                val packageName = entry.arguments?.getString("packageName").orEmpty()
                val label = apps.firstOrNull { it.packageName == packageName }?.label
                    ?: rememberAppLabel(packageName)
                    ?: packageName

                NewRuleScreen(
                    packageName = packageName,
                    appLabel = label,
                    onValidate = { start, end ->
                        viewModel.createRule(packageName, label, start, end) { ruleId ->
                            navController.navigate(Routes.ruleDetail(ruleId)) {
                                popUpTo(Routes.APPS)
                            }
                        }
                    }
                )
            }

            composable(Routes.RULE_DETAIL) { entry ->
                val ruleId = entry.arguments?.getString("ruleId").orEmpty()
                val rule = rules.firstOrNull { it.id == ruleId }

                if (rule == null) {
                    LaunchedEffect(ruleId) { navController.navigateUp() }
                } else {
                    RuleDetailScreen(
                        rule = rule,
                        onScheduleChange = { start, end -> viewModel.updateSchedule(rule.id, start, end) },
                        onEnabledChange = { viewModel.setEnabled(rule.id, it) },
                        onUnblock = { viewModel.unblock(rule.id) },
                        onDelete = {
                            viewModel.deleteRule(rule.id)
                            navController.navigateUp()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberAppLabel(packageName: String): String? {
    val context = LocalContext.current
    val label by androidx.compose.runtime.produceState<String?>(initialValue = null, packageName) {
        value = InstalledApps.labelFor(context, packageName)
    }
    return label
}

@Composable
private fun BottomBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == Routes.APPS,
            onClick = { navController.navigateTopLevel(Routes.APPS) },
            icon = { Icon(Icons.Filled.Apps, contentDescription = null) },
            label = { Text("Applications") }
        )
        NavigationBarItem(
            selected = currentRoute == Routes.RULES,
            onClick = { navController.navigateTopLevel(Routes.RULES) },
            icon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
            label = { Text("Règles") }
        )
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
