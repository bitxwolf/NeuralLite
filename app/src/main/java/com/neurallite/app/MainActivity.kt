package com.neurallite.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neurallite.app.models.ModelCatalog
import com.neurallite.app.ui.components.DrawerContent
import com.neurallite.app.ui.components.DrawerTab
import com.neurallite.app.ui.components.ObsidianTopBar
import com.neurallite.app.ui.screens.ChatScreen
import com.neurallite.app.ui.screens.ModelsScreen
import com.neurallite.app.ui.screens.ServerScreen
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteTheme
import com.neurallite.app.viewmodel.NeuralliteViewModel
import kotlinx.coroutines.launch

/**
 * Primary bottom navigation hubs. Hardware & Config live in the segmented slide-over drawer.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    data object Chat : Screen("chat", "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline)
    data object Models : Screen("models", "Models", Icons.Filled.Layers, Icons.Outlined.Layers)
    data object Server : Screen("server", "Server", Icons.Filled.Dns, Icons.Outlined.Dns)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            NeuralliteTheme {
                MainAppScreen()
            }
        }
    }
}

@Composable
fun MainAppScreen(viewModel: NeuralliteViewModel = viewModel()) {
    val navController = rememberNavController()
    val screens = listOf(Screen.Chat, Screen.Models, Screen.Server)

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var activeDrawerTab by rememberSaveable { mutableStateOf(DrawerTab.HARDWARE) }
    var showChatModelSelector by rememberSaveable { mutableStateOf(false) }
    var drawerWidthPx by remember { mutableFloatStateOf(0f) }
    val showDrawerContent by remember {
        derivedStateOf {
            val offset = drawerState.currentOffset
            val draggedIntoView = drawerWidthPx > 0f && !offset.isNaN() && offset > -drawerWidthPx + 1f
            drawerState.isOpen ||
                drawerState.isAnimationRunning ||
                drawerState.targetValue == DrawerValue.Open ||
                draggedIntoView
        }
    }
    val coroutineScope = rememberCoroutineScope()

    val hardwareProfile by viewModel.hardwareProfile.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentScreen = screens.firstOrNull { screen ->
        currentDestination?.hierarchy?.any { it.route == screen.route } == true
    } ?: Screen.Chat

    val activeModelName = activeModelId?.let { ModelCatalog.getModelById(it)?.displayName }

    fun openDrawer(tab: DrawerTab) {
        activeDrawerTab = tab
        coroutineScope.launch { drawerState.open() }
    }

    fun navigateToHub(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !drawerState.isOpen || activeDrawerTab == DrawerTab.HARDWARE,
        scrimColor = NeuralliteColors.canvas.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NeuralliteColors.canvas,
                drawerContentColor = NeuralliteColors.textPrimary,
                windowInsets = WindowInsets(0),
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 360.dp)
                    .onSizeChanged { drawerWidthPx = it.width.toFloat() },
            ) {
                if (showDrawerContent) {
                    DrawerContent(
                        viewModel = viewModel,
                        activeTab = activeDrawerTab,
                        onSelectTab = { activeDrawerTab = it },
                        onClose = { coroutineScope.launch { drawerState.close() } },
                    )
                }
            }
        },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NeuralliteColors.canvas,
            topBar = {
                ObsidianTopBar(
                    hardwareTier = hardwareProfile?.tier,
                    hubTitle = currentScreen.title,
                    isChatHub = currentScreen == Screen.Chat,
                    activeModelName = activeModelName,
                    showClearChat = chatMessages.isNotEmpty(),
                    onOpenDrawer = { openDrawer(activeDrawerTab) },
                    onOpenHardware = { openDrawer(DrawerTab.HARDWARE) },
                    onOpenConfig = { openDrawer(DrawerTab.CONFIG) },
                    onModelSelectorClick = { showChatModelSelector = true },
                    onClearChatClick = { viewModel.clearChat() },
                )
            },
            bottomBar = {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = NeuralliteColors.borderHairline)
                    NavigationBar(
                        containerColor = NeuralliteColors.surfaceLevel1,
                        contentColor = NeuralliteColors.textPrimary,
                    ) {
                        screens.forEach { screen ->
                            val selected = currentScreen == screen
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToHub(screen.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) screen.selectedIcon else screen.unselectedIcon,
                                        contentDescription = screen.title,
                                    )
                                },
                                label = { Text(screen.title) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeuralliteColors.primary,
                                    selectedTextColor = NeuralliteColors.primary,
                                    indicatorColor = NeuralliteColors.surfaceLevel3,
                                    unselectedIconColor = NeuralliteColors.textMuted,
                                    unselectedTextColor = NeuralliteColors.textMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Chat.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            ) {
                composable(Screen.Chat.route) {
                    ChatScreen(
                        viewModel = viewModel,
                        showModelSelector = showChatModelSelector,
                        onOpenModelSelector = { showChatModelSelector = true },
                        onDismissModelSelector = { showChatModelSelector = false },
                        onNavigateToModels = { navigateToHub(Screen.Models.route) },
                    )
                }
                composable(Screen.Models.route) {
                    ModelsScreen(
                        viewModel = viewModel,
                        onOpenHardwareDrawer = { openDrawer(DrawerTab.HARDWARE) },
                    )
                }
                composable(Screen.Server.route) {
                    ServerScreen(viewModel = viewModel)
                }
            }
        }
    }
}
