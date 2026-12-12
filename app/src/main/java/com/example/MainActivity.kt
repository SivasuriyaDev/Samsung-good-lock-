package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.ModulesScreen
import com.example.ui.screens.TweaksScreen
import com.example.ui.theme.OneTweakTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiFeedbackEvent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OneTweakTheme {
                OneTweakApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneTweakApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshAll()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiFeedbackEvent.Snackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is UiFeedbackEvent.Toast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackHandler(enabled = uiState.selectedTab != AppTab.MODULES) {
        viewModel.selectTab(AppTab.MODULES)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = uiState.selectedTab == AppTab.MODULES,
                            onClick = { viewModel.selectTab(AppTab.MODULES) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == AppTab.MODULES) {
                                        Icons.Rounded.Apps
                                    } else {
                                        Icons.Outlined.Apps
                                    },
                                    contentDescription = stringResource(R.string.tab_modules)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_modules)) },
                            modifier = Modifier.testTag("nav_tab_modules")
                        )
                        NavigationBarItem(
                            selected = uiState.selectedTab == AppTab.TWEAKS,
                            onClick = { viewModel.selectTab(AppTab.TWEAKS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == AppTab.TWEAKS) {
                                        Icons.Rounded.Tune
                                    } else {
                                        Icons.Outlined.Tune
                                    },
                                    contentDescription = stringResource(R.string.tab_tweaks)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_tweaks)) },
                            modifier = Modifier.testTag("nav_tab_tweaks")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = uiState.selectedTab == AppTab.MODULES,
                            onClick = { viewModel.selectTab(AppTab.MODULES) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == AppTab.MODULES) {
                                        Icons.Rounded.Apps
                                    } else {
                                        Icons.Outlined.Apps
                                    },
                                    contentDescription = stringResource(R.string.tab_modules)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_modules)) },
                            modifier = Modifier.testTag("rail_tab_modules")
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == AppTab.TWEAKS,
                            onClick = { viewModel.selectTab(AppTab.TWEAKS) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == AppTab.TWEAKS) {
                                        Icons.Rounded.Tune
                                    } else {
                                        Icons.Outlined.Tune
                                    },
                                    contentDescription = stringResource(R.string.tab_tweaks)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_tweaks)) },
                            modifier = Modifier.testTag("rail_tab_tweaks")
                        )
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(
                        targetState = uiState.selectedTab,
                        animationSpec = tween(durationMillis = 220),
                        modifier = Modifier.widthIn(max = 760.dp),
                        label = "tabCrossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.MODULES -> ModulesScreen(
                                uiState = uiState,
                                onRefreshClick = viewModel::refreshAll,
                                onSearchQueryChange = viewModel::onSearchQueryChange,
                                onToggleCompatibleFilter = viewModel::onToggleCompatibleFilter,
                                onClearFilters = viewModel::clearFilters,
                                onModuleClick = viewModel::onModuleClicked
                            )
                            AppTab.TWEAKS -> TweaksScreen(
                                uiState = uiState,
                                onShizukuActionClick = viewModel::onShizukuActionClicked,
                                onAnimationScaleSelected = viewModel::onAnimationScaleSelected,
                                onApplyRefreshRate = viewModel::onApplyRefreshRate,
                                onResetRefreshRate = viewModel::onResetRefreshRate,
                                onToggleStatusBarIcon = viewModel::onToggleStatusBarIcon,
                                onResetAllTweaks = viewModel::onResetAllTweaks
                            )
                        }
                    }
                }
            }
        }
    }
}
