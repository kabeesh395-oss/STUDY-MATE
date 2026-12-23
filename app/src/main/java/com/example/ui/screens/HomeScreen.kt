package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entities.SubjectEntity
import com.example.ui.components.AnimatedBarChart
import com.example.ui.components.AnimatedStreakFlame
import com.example.ui.components.BenDailyWelcomeDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.BgDark
import com.example.ui.theme.CardBorderDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.CyberPink
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueDark
import com.example.ui.theme.ElectricBlueLight
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MutedText
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.studyDeskColors
import com.example.ui.theme.SurfaceDark
import com.example.ui.viewmodel.StudyViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDailyWelcomeDialog by remember { mutableStateOf(false) }
    val subjectsList by viewModel.subjects.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()

    val displayName = userProfile?.name?.trim()?.takeIf { it.isNotBlank() } ?: "Student"
    val colors = MaterialTheme.colorScheme
    val desk = studyDeskColors(colors.background == BgDark)
    val animatedProgress by animateFloatAsState(
        targetValue = (userProfile?.semesterProgressPercent ?: 0).coerceIn(0, 100) / 100f,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "semesterProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(desk.canvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.navigateTo("SETTINGS") }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = desk.ink)
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "StudyMate AI",
                                tint = desk.accent, modifier = Modifier.size(23.dp))
                            Text("StudyMate", style = MaterialTheme.typography.titleLarge,
                                color = desk.ink, fontWeight = FontWeight.Black)
                        }
                        IconButton(onClick = { viewModel.navigateTo("SEARCH") }, modifier = Modifier.testTag("home_search_btn")) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = desk.ink)
                        }
                        IconButton(onClick = { viewModel.navigateTo("PROFILE") }) {
                            Box(
                                modifier = Modifier.size(38.dp).background(desk.selected, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = "Open profile", tint = desk.ink)
                            }
                        }
                    }
                    Text("Ready to learn?", style = MaterialTheme.typography.displayLarge,
                        color = desk.ink, fontWeight = FontWeight.Black)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Hi, $displayName. Make one small step today.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = desk.secondary
                        )
                        IconButton(
                            onClick = { viewModel.toggleThemeMode() },
                            modifier = Modifier.testTag("theme_toggle_btn")
                        ) {
                            Icon(
                                if (themeMode == "LIGHT") Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Switch theme", tint = desk.ink
                            )
                        }
                        IconButton(onClick = { viewModel.navigateTo("NOTIFICATIONS") },
                            modifier = Modifier.testTag("home_notifications_btn")) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = desk.ink)
                        }
                    }
                }
            }
            item {
                // A one-shot decor-only entrance uses Compose's platform animation duration scale.
                // It never delays the CTA, and a disabled animation scale immediately settles.
                var artworkReady by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { artworkReady = true }
                val artScale by animateFloatAsState(
                    targetValue = if (artworkReady) 1f else 0.96f,
                    animationSpec = tween(320, easing = FastOutSlowInEasing), label = "deskArtwork"
                )
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= 330.dp && LocalDensity.current.fontScale <= 1.15f
                    val artwork: @Composable (Modifier) -> Unit = { artModifier ->
                        Image(
                            painterResource(R.drawable.ic_study_desk_notebook),
                            contentDescription = null,
                            modifier = artModifier.graphicsLayer { scaleX = artScale; scaleY = artScale }
                        )
                    }
                    val action: @Composable (Modifier) -> Unit = { actionModifier ->
                        Column(actionModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Build your study session", style = MaterialTheme.typography.headlineSmall,
                                color = desk.ink, fontWeight = FontWeight.Black)
                            Button(
                                onClick = { viewModel.navigateTo("UPLOAD") },
                                colors = ButtonDefaults.buttonColors(containerColor = desk.accent, contentColor = desk.onAccent),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("home_import_notes_cta"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Text("Choose study material", style = MaterialTheme.typography.bodyMedium,
                                    color = desk.onAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (wide) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            artwork(Modifier.weight(0.9f).height(148.dp))
                            action(Modifier.weight(1.1f))
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            artwork(Modifier.size(120.dp))
                            action(Modifier.fillMaxWidth())
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your progress", style = MaterialTheme.typography.titleLarge,
                        color = desk.ink, fontWeight = FontWeight.Black)
                    if (userProfile == null) {
                        Text("Your progress will appear after your profile is available.",
                            color = desk.secondary, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Semester progress", Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium, color = desk.secondary)
                            Text("${(userProfile?.semesterProgressPercent ?: 0).coerceIn(0, 100)}% complete",
                                style = MaterialTheme.typography.bodyMedium, color = desk.ink,
                                fontWeight = FontWeight.Bold)
                        }
                        Box(
                            Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(desk.track)
                                .progressSemantics((userProfile?.semesterProgressPercent ?: 0).coerceIn(0, 100) / 100f)
                        ) {
                            Box(
                                Modifier.fillMaxHeight().fillMaxWidth(animatedProgress)
                                    .clip(CircleShape).background(desk.accent)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudyDeskStat(Icons.Default.Whatshot, "${userProfile?.streakDays ?: 0}", "day streak",
                                Modifier.weight(1f))
                            StudyDeskStat(Icons.Default.Bolt, "${userProfile?.xpPoints ?: 0}", "XP",
                                Modifier.weight(1f))
                            StudyDeskStat(Icons.Default.Paid, "${userProfile?.coins ?: 0}", "coins",
                                Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Column {
                    Text("Study tools", style = MaterialTheme.typography.titleLarge,
                        color = desk.ink, fontWeight = FontWeight.Black)
                    val tools = listOf(
                        DeskTool("AI Tutor", "Study help and explanations", Icons.Default.Psychology, "AI_CHAT"),
                        DeskTool("Practice tests", "Check your understanding", Icons.Default.Checklist, "EXAM_MODE"),
                        DeskTool("Notes", "Find saved study notes", Icons.Default.Book, "SEARCH"),
                        DeskTool("Questions", "Browse your question bank", Icons.Default.Folder, "QUESTION_BANK"),
                        DeskTool("Documents", "Add a study document", Icons.Default.Storage, "UPLOAD"),
                        DeskTool("Flashcards", "Review what you learned", Icons.Default.AutoAwesome, "FLASHCARDS"),
                        DeskTool("Bookmarks", "Open your revision planner", Icons.Default.Bookmark, "REVISION")
                    )
                    tools.forEachIndexed { index, tool ->
                        StudyDeskToolRow(tool) { viewModel.navigateTo(tool.route) }
                        if (index < tools.lastIndex) HorizontalDivider(color = desk.divider)
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("home_ben_companion"),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline,
                    onClick = { showDailyWelcomeDialog = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(colors.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = colors.onSurface)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Ben companion", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("Open your daily learning session", style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            // Question Paper Bank Feature Banner Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.navigateTo("QUESTION_BANK") }
                        .testTag("home_question_bank_banner"),
                    cornerRadius = 24.dp,
                    backgroundColor = colors.surface,
                    borderColor = ElectricBlue.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ElectricBlue.copy(alpha = 0.15f))
                                    .border(1.dp, ElectricBlue, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = "Question Paper Bank",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "Question Paper Bank",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "Explore internal, model and semester question papers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Go",
                            tint = ElectricBlue,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
            }

            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().testTag("home_subject_summary"),
                    cornerRadius = 20.dp,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Column(Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Your library", style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface, fontWeight = FontWeight.Bold)
                        Text("${subjectsList.size} subjects • ${subjectsList.count { it.isFavorite }} favorites",
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        TextButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("create_subject_fab")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create subject", color = colors.onSurface)
                        }
                    }
                }
            }

            // Subjects Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Subjects",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    TextButton(onClick = { viewModel.navigateTo("SEARCH") }) {
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricBlue
                        )
                    }
                }
            }

            // Subjects Cards List
            item {
                var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }

                if (subjectsList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Subjects Available",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create a subject to organize notes and syllabus units.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        subjectsList.forEach { subject ->
                            SubjectCardItem(
                                subject = subject,
                                onSelect = {
                                    viewModel.selectSubject(subject)
                                    viewModel.navigateTo("SUBJECT_DETAIL")
                                },
                                onAiClick = {
                                    viewModel.selectSubject(subject)
                                    viewModel.navigateTo("AI_CHAT")
                                },
                                onToggleFavorite = { viewModel.toggleFavoriteSubject(subject) },
                                onEdit = { editingSubject = subject },
                                onDelete = { viewModel.deleteSubject(subject.id) }
                            )
                        }
                    }
                }

                if (editingSubject != null) {
                    EditSubjectDialog(
                        subject = editingSubject!!,
                        onDismiss = { editingSubject = null },
                        onSave = { updated ->
                            viewModel.updateSubject(updated)
                            editingSubject = null
                        }
                    )
                }
            }
        }

        // Ben Daily Welcome Dialog
        if (showDailyWelcomeDialog) {
            BenDailyWelcomeDialog(
                streakDays = userProfile?.streakDays ?: 0,
                onClaimReward = { xp, coins ->
                    viewModel.addXpAndCoins(xp, coins)
                    viewModel.navigateTo("AI_CHAT")
                },
                onDismiss = { showDailyWelcomeDialog = false }
            )
        }

        // Create Subject Modal Dialog
        if (showCreateDialog) {
            CreateSubjectDialog(
                onDismiss = { showCreateDialog = false },
                onCreate = { name, code, sem, category ->
                    viewModel.createSubject(name, code, sem, category)
                    showCreateDialog = false
                }
            )
        }
    }
}

private data class DeskTool(val label: String, val detail: String, val icon: ImageVector, val route: String)

@Composable
private fun StudyDeskStat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    val desk = studyDeskColors(MaterialTheme.colorScheme.background == BgDark)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = desk.ink, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = desk.ink, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = desk.secondary)
    }
}

@Composable
private fun StudyDeskToolRow(tool: DeskTool, onClick: () -> Unit) {
    val desk = studyDeskColors(MaterialTheme.colorScheme.background == BgDark)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(44.dp).background(desk.toolTint, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center) {
            Icon(tool.icon, contentDescription = null, tint = desk.ink, modifier = Modifier.size(23.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tool.label, style = MaterialTheme.typography.titleMedium, color = desk.ink)
            Text(tool.detail, style = MaterialTheme.typography.bodySmall, color = desk.secondary)
        }
        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = desk.ink)
    }
}

@Composable
fun ShortcutPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .width(82.dp)
            .height(72.dp),
        cornerRadius = 20.dp,
        backgroundColor = SurfaceDark,
        borderColor = GlassBorder,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = ElectricBlue, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 10.sp,
                color = SecondaryText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubjectCardItem(
    subject: SubjectEntity,
    onSelect: () -> Unit,
    onAiClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${subject.id}"),
        cornerRadius = 28.dp,
        backgroundColor = colors.surface,
        borderColor = if (subject.isFavorite) ElectricBlue.copy(alpha = 0.5f) else colors.outline,
        onClick = onSelect
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when (subject.iconCategory) {
                                    "AI" -> ElectricBlue
                                    "CODE" -> CyberPurple
                                    "DATA" -> Color(0xFFD97706)
                                    "MATH" -> CyberPink
                                    else -> ElectricBlue
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (subject.iconCategory) {
                                "AI" -> Icons.Default.Psychology
                                "CODE" -> Icons.Default.Terminal
                                "DATA" -> Icons.Default.Storage
                                "MATH" -> Icons.Default.Functions
                                else -> Icons.Default.Book
                            },
                            contentDescription = subject.name,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "${subject.code} • ${subject.semester}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = colors.onSurfaceVariant)
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(colors.surfaceVariant)
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (subject.isFavorite) "Unfavorite" else "Favorite", color = colors.onSurface) },
                            leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = ElectricBlue) },
                            onClick = {
                                onToggleFavorite()
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Subject", color = colors.onSurface) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = ElectricBlue) },
                            onClick = {
                                onEdit()
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Subject", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                onDelete()
                                showMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Completion Progress Bar
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((subject.completionPercentage / 100f).coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(
                                if (subject.iconCategory == "CODE") CyberPurple else ElectricBlue
                            )
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${subject.completionPercentage}% Complete",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSelect,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Continue", color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onAiClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueDark, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Tutor", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CategorySelector(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    val categories = listOf("AI", "CODE", "DATA", "MATH", "TECH")
    Column {
        Text("Category Icon", style = MaterialTheme.typography.labelMedium, color = SecondaryText, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val isSelected = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) ElectricBlue else SurfaceDark)
                        .border(1.dp, if (isSelected) ElectricBlue else GlassBorder, RoundedCornerShape(10.dp))
                        .clickable { onCategorySelected(cat) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) Color.White else SecondaryText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CreateSubjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, code: String, sem: String, category: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("Semester 5") }
    var category by remember { mutableStateOf("AI") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Subject", color = PrimaryText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name (e.g. Compiler Design)", color = SecondaryText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_subject_name")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Subject Code (e.g. CS8592)", color = SecondaryText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_subject_code")
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester", color = SecondaryText) },
                    modifier = Modifier.fillMaxWidth()
                )
                CategorySelector(
                    selectedCategory = category,
                    onCategorySelected = { category = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onCreate(name, code, semester, category)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("Create Subject", color = PrimaryText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SecondaryText)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun EditSubjectDialog(
    subject: SubjectEntity,
    onDismiss: () -> Unit,
    onSave: (SubjectEntity) -> Unit
) {
    var name by remember { mutableStateOf(subject.name) }
    var code by remember { mutableStateOf(subject.code) }
    var semester by remember { mutableStateOf(subject.semester) }
    var category by remember { mutableStateOf(subject.iconCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Subject", color = PrimaryText, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name", color = SecondaryText) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Subject Code", color = SecondaryText) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester", color = SecondaryText) },
                    modifier = Modifier.fillMaxWidth()
                )
                CategorySelector(
                    selectedCategory = category,
                    onCategorySelected = { category = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            subject.copy(
                                name = name.trim(),
                                code = code.trim(),
                                semester = semester.trim(),
                                iconCategory = category
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
            ) {
                Text("Save Changes", color = PrimaryText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SecondaryText)
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.heightIn(min = 104.dp),
        cornerRadius = 16.dp,
        backgroundColor = MaterialTheme.colorScheme.surface,
        borderColor = MaterialTheme.colorScheme.outline,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(containerColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

