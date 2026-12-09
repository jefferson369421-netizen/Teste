package com.example.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.routes.AppRoute

data class TopLevelDestination(
    val route: AppRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

val topLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoute.Dashboard,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_dashboard",
    ),
    TopLevelDestination(
        route = AppRoute.Conference,
        labelRes = R.string.nav_conference,
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_conference",
    ),
    TopLevelDestination(
        route = AppRoute.History,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history",
    ),
    TopLevelDestination(
        route = AppRoute.Reports,
        labelRes = R.string.nav_reports,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_reports",
    ),
    TopLevelDestination(
        route = AppRoute.Settings,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveAppScaffold(
    currentRoute: AppRoute?,
    showNavigation: Boolean,
    drawerState: DrawerState,
    activeRoomName: String?,
    itemCount: Int,
    backupCount: Int,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenImport: () -> Unit,
    onRequestClearList: () -> Unit,
    onExitToOnboarding: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val topBarTitle = when (currentRoute) {
        AppRoute.Dashboard -> stringResource(R.string.app_name)
        AppRoute.Conference -> activeRoomName ?: "Conferência"
        AppRoute.History -> "Histórico"
        AppRoute.Reports -> "Relatórios"
        AppRoute.Settings -> "Ajustes"
        else -> stringResource(R.string.app_name)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showNavigation,
        drawerContent = {
            AppAccordionDrawerContent(
                activeRoomName = activeRoomName,
                itemCount = itemCount,
                backupCount = backupCount,
                onNavigateRoute = onNavigate,
                onRequestClearList = onRequestClearList,
                onExitToOnboarding = onExitToOnboarding,
                onCloseDrawer = onCloseDrawer,
            )
        },
    ) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            val topBar: @Composable () -> Unit = {
                if (showNavigation) {
                    TopAppBar(
                        title = { Text(topBarTitle) },
                        navigationIcon = {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("open_accordion_menu_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Abrir menu lateral",
                                )
                            }
                        },
                        actions = {
                            FilledTonalButton(
                                onClick = onOpenImport,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("topbar_import_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FileUpload,
                                    contentDescription = "Importar Lista",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Importar")
                            }
                        },
                    )
                }
            }

            if (useNavigationRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = showNavigation) {
                        NavigationRail(
                            modifier = Modifier.testTag("adaptive_navigation_rail"),
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val label = stringResource(dest.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onNavigate(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                    Scaffold(
                        topBar = topBar,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
                        content = content,
                    )
                }
            } else {
                Scaffold(
                    topBar = topBar,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { AppSnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (showNavigation) {
                            NavigationBar(
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .testTag("adaptive_navigation_bar"),
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = stringResource(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { onNavigate(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }
                    },
                    content = content,
                )
            }
        }
    }
}
