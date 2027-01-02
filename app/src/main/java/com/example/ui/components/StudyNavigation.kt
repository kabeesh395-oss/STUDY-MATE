package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BgDark
import com.example.ui.theme.studyDeskColors

private data class StudyTab(val route: String, val label: String, val inactive: ImageVector, val active: ImageVector)
private data class StudyShortcut(val route: String, val label: String, val icon: ImageVector)

private val studyTabs = listOf(
    StudyTab("HOME", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    StudyTab("QUESTION_BANK", "Library", Icons.Outlined.FolderOpen, Icons.Filled.Folder),
    StudyTab("AI_CHAT", "AI Tutor", Icons.Outlined.ChatBubbleOutline, Icons.Filled.Chat),
    StudyTab("EXAM_MODE", "Tests", Icons.Outlined.Quiz, Icons.Filled.Quiz)
)

private val drawerGroups = listOf(
    "Study" to listOf(
        StudyShortcut("REVISION", "Revision planner", Icons.Filled.Schedule),
        StudyShortcut("FLASHCARDS", "Flashcards", Icons.Filled.Style),
        StudyShortcut("QUIZ", "Practice quiz", Icons.Filled.Quiz)
    ),
    "Progress" to listOf(
        StudyShortcut("ANALYTICS", "Progress analytics", Icons.Filled.BarChart),
        StudyShortcut("GAMIFICATION", "Achievements", Icons.Filled.EmojiEvents),
        StudyShortcut("CAREER_HUB", "Career", Icons.Filled.Work)
    ),
    "Account" to listOf(
        StudyShortcut("PROFILE", "Profile & settings", Icons.Filled.Person),
        StudyShortcut("NOTIFICATIONS", "Notifications", Icons.Filled.Notifications)
    )
)

val studyDockRoutes = studyTabs.map { it.route }.toSet()

private fun selectedStudyTab(screen: String): String = screen

/** Horizontal swipes belong only to this dock; scrollable pages, chat input and Android's edges remain untouched. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomNavBar(
    currentScreen: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onOpenDrawer: (() -> Unit)? = null
) {
    val desk = studyDeskColors(MaterialTheme.colorScheme.background == BgDark)
    val selectedRoute = selectedStudyTab(currentScreen)
    val latestNavigate by rememberUpdatedState(onNavigate)
    val latestRoute by rememberUpdatedState(selectedRoute)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val swipeThreshold = with(LocalDensity.current) { 48.dp.toPx() }
    val tabHeight by animateDpAsState(if (compact) 48.dp else 60.dp, tween(180), label = "dockHeight")
    val iconSize by animateDpAsState(if (compact) 20.dp else 23.dp, tween(180), label = "dockIconSize")
    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // A full-width launcher for the existing real subject/note search; no dummy search results.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (onOpenDrawer != null) {
                IconButton(onClick = onOpenDrawer, modifier = Modifier.size(48.dp).testTag("nav_open_drawer")) {
                    Icon(Icons.Filled.Menu, contentDescription = "Open navigation drawer", tint = desk.ink)
                }
            }
            Surface(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                    .testTag("nav_bottom_search")
                    .clickable(role = Role.Button, onClick = { onNavigate("SEARCH") }),
                shape = CircleShape,
                color = desk.selected
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = desk.ink)
                    Text("Search study material", color = desk.ink, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth()
                .testTag(if (compact) "study_navigation_compact" else "study_navigation_expanded"),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, desk.divider),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup().testTag("nav_dock_tabs")
                    .pointerInput(rtl, swipeThreshold) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragCancel = { total = 0f },
                            onDragEnd = {
                                val start = studyTabs.indexOfFirst { it.route == latestRoute }
                                if (start >= 0 && kotlin.math.abs(total) >= swipeThreshold) {
                                    val step = if ((total < 0f) xor rtl) 1 else -1
                                    val target = start + step
                                    if (target in studyTabs.indices) latestNavigate(studyTabs[target].route)
                                }
                                total = 0f
                            }
                        ) { change, amount ->
                            change.consume()
                            total += amount
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                studyTabs.forEach { item ->
                    val isSelected = selectedRoute == item.route
                    val iconColor by animateColorAsState(
                        if (isSelected) desk.ink else desk.secondary, tween(180), label = "tabColor"
                    )
                    val tint by animateColorAsState(
                        if (isSelected) desk.selected else desk.selected.copy(alpha = 0f),
                        tween(180), label = "tabHighlight"
                    )
                    val iconScale by animateFloatAsState(
                        if (isSelected) 1.08f else 1f, tween(180), label = "tabScale"
                    )
                    Box(Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().heightIn(min = tabHeight)
                                .clip(RoundedCornerShape(24.dp))
                                .testTag("nav_item_${item.route.lowercase()}")
                                .semantics { selected = isSelected }
                                .clickable(role = Role.Tab, onClick = { onNavigate(item.route) }).padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(Modifier.size(width = 37.dp, height = if (compact) 24.dp else 29.dp)
                                .background(tint, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(
                                    if (isSelected) item.active else item.inactive,
                                    contentDescription = null,
                                    tint = iconColor,
                                    modifier = Modifier.size(iconSize).graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                )
                            }
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = iconColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudyNavigationDrawer(
    drawerState: DrawerState,
    onClose: () -> Unit,
    currentScreen: String,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val desk = studyDeskColors(MaterialTheme.colorScheme.background == BgDark)
    ModalNavigationDrawer(
        drawerState = drawerState,
        // The OS owns edge/back gestures; the explicit menu button opens this drawer.
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Study desk", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = desk.ink, modifier = Modifier.weight(1f))
                        IconButton(onClick = onClose) {
                            Icon(Icons.Filled.Close, contentDescription = "Close navigation drawer", tint = desk.ink)
                        }
                    }
                    Text("Jump to your workspace", color = desk.secondary,
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    drawerGroups.forEach { (heading, destinations) ->
                        Text(heading, style = MaterialTheme.typography.labelMedium,
                            color = desk.secondary, modifier = Modifier.padding(top = 8.dp, start = 12.dp))
                        destinations.forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = currentScreen == item.route,
                            onClick = { onNavigate(item.route) },
                            icon = { Icon(item.icon, contentDescription = null) },
                            modifier = Modifier.testTag("nav_drawer_${item.route.lowercase()}")
                        )
                        }
                    }
                }
            }
        },
        content = content
    )
}
