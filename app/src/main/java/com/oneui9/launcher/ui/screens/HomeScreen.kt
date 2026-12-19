package com.oneui9.launcher.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneui9.launcher.data.AppRepository
import com.oneui9.launcher.data.InstalledApp
import com.oneui9.launcher.data.LauncherPrefs
import com.oneui9.launcher.ui.components.OneUiAppIcon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    apps: List<InstalledApp>,
    prefs: LauncherPrefs,
    onRestartEdgeService: () -> Unit
) {
    val context = LocalContext.current
    var drawerOpen by remember { mutableStateOf(false) }
    var shadeOpen by remember { mutableStateOf(false) }
    var shadeQuickTab by remember { mutableStateOf(true) }
    var settingsOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, d MMMM", Locale("ru")).format(Date()) }

    val dockApps = remember(apps) { AppRepository.pickSmartDockApps(apps) }
    val nonDockApps = remember(apps, dockApps) {
        val dockSet = dockApps.map { it.packageName }.toSet()
        apps.filterNot { it.packageName in dockSet }
    }
    val page1Apps = remember(nonDockApps, prefs.gridCols) { nonDockApps.take(prefs.gridCols * 3) }
    val page2Apps = remember(nonDockApps, prefs.gridCols) { nonDockApps.drop(prefs.gridCols * 3).take(prefs.gridCols * 4) }

    val pagerState = rememberPagerState(pageCount = { 2 })
    val springSpec = spring<IntOffset>(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    if (dragAmount > 28f && !drawerOpen && !settingsOpen) {
                        shadeQuickTab = change.position.x > size.width / 2f
                        shadeOpen = true
                    } else if (dragAmount < -28f && !shadeOpen && !settingsOpen) {
                        drawerOpen = true
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                if (page == 0) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (prefs.showNowBrief) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color(0x99121724))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                                    .clickable { settingsOpen = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("NOW BRIEF • ONE UI 9", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Настройка иконок, шторки и Edge", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0x88121724))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(timeStr, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
                                Text(dateStr, color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = { shadeQuickTab = true; shadeOpen = true },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Панель 8.5", fontSize = 12.sp)
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(prefs.gridCols),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(page1Apps, key = { it.packageName }) { app ->
                                OneUiAppIcon(
                                    app = app,
                                    style = prefs.iconStyle,
                                    shape = prefs.iconShape,
                                    sizeDp = prefs.iconSizeDp,
                                    showLabel = prefs.showLabels
                                ) {
                                    AppRepository.launchApp(context, app.packageName)
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(prefs.gridCols),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize().padding(top = 8.dp)
                    ) {
                        items(page2Apps, key = { it.packageName }) { app ->
                            OneUiAppIcon(
                                app = app,
                                style = prefs.iconStyle,
                                shape = prefs.iconShape,
                                sizeDp = prefs.iconSizeDp,
                                showLabel = prefs.showLabels
                            ) {
                                AppRepository.launchApp(context, app.packageName)
                            }
                        }
                    }
                }
            }

            // Page indicator dots + Now Bar + Glass Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.4f))
                        )
                    }
                }

                if (prefs.showNowBar) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xE00A0E18))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .clickable { drawerOpen = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Now Bar • Все приложения ↑", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0x88121724))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dockApps.forEach { app ->
                        OneUiAppIcon(
                            app = app,
                            style = prefs.iconStyle,
                            shape = prefs.iconShape,
                            sizeDp = 50,
                            showLabel = false
                        ) {
                            AppRepository.launchApp(context, app.packageName)
                        }
                    }
                }
            }
        }

        // App Drawer
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(animationSpec = springSpec) { it } + fadeIn(),
            exit = slideOutVertically(animationSpec = springSpec) { it } + fadeOut()
        ) {
            val filtered = remember(apps, searchQuery) {
                if (searchQuery.isBlank()) apps else apps.filter { it.label.contains(searchQuery, ignoreCase = true) }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEA0C101A))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Все приложения (${filtered.size})", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { drawerOpen = false }) { Text("Закрыть") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(prefs.gridCols),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        OneUiAppIcon(
                            app = app,
                            style = prefs.iconStyle,
                            shape = prefs.iconShape,
                            sizeDp = prefs.iconSizeDp,
                            showLabel = true
                        ) {
                            drawerOpen = false
                            AppRepository.launchApp(context, app.packageName)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск приложений (One UI 9)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Split Quick Panel & Notification Shade
        AnimatedVisibility(
            visible = shadeOpen,
            enter = slideInVertically(animationSpec = springSpec) { -it } + fadeIn(),
            exit = slideOutVertically(animationSpec = springSpec) { -it } + fadeOut()
        ) {
            QuickPanelOverlay(
                showQuickPanel = shadeQuickTab,
                onSwitchTab = { shadeQuickTab = it },
                onDismiss = { shadeOpen = false },
                onOpenSettings = { shadeOpen = false; settingsOpen = true }
            )
        }

        // Settings Sheet
        AnimatedVisibility(visible = settingsOpen, enter = fadeIn(), exit = fadeOut()) {
            SettingsSheet(
                prefs = prefs,
                onRestartEdgeService = onRestartEdgeService,
                onClose = { settingsOpen = false }
            )
        }
    }
}
