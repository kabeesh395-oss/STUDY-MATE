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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
    val animatedProgress by animateFloatAsState(
        targetValue = (userProfile?.semesterProgressPercent ?: 0).coerceIn(0, 100) / 100f,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "semesterProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 24.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Bold Header Section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Minimal Top App Bar with Centered Logo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.navigateTo("SETTINGS") },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(1.dp, colors.outline, CircleShape)
                        ) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu", tint = colors.onSurface)
                        }

                        // Centered Lightning "S" Logo
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.background)
                                .border(1.dp, colors.outline, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_lightning_s_logo),
                                contentDescription = "StudyMate AI",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Quick Theme Switcher Button (Sun/Moon)
                            IconButton(
                                onClick = { viewModel.toggleThemeMode() },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    .semantics { contentDescription = "Switch theme" }
                                    .testTag("theme_toggle_btn")
                            ) {
                                Text(
                                    text = if (themeMode == "LIGHT") "☀️" else "🌙",
                                    fontSize = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = { viewModel.navigateTo("SEARCH") },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .border(1.dp, colors.outline, CircleShape)
                                    .testTag("home_search_btn")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = colors.onSurface)
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Notifications (no badge until unread state is available)
                            Box {
                                IconButton(
                                    onClick = { viewModel.navigateTo("NOTIFICATIONS") },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                        .border(1.dp, colors.outline, CircleShape)
                                        .testTag("home_notifications_btn")
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.Notifications,
                                        contentDescription = "Notifications",
                                        tint = colors.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // User Welcome Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Hi, $displayName",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = colors.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Let's continue your learning journey",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }

                        // Avatar with Blue Gradient Border
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(ElectricBlue, ElectricBlueDark)))
                                .padding(1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.background)
                                    .clickable { viewModel.navigateTo("PROFILE") }
                                    .semantics { contentDescription = "Open profile" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = ElectricBlue
                                )
                            }
                        }
                    }
                }
            }

            item {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val compact = maxWidth < 380.dp
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 8.dp,
                        backgroundColor = colors.surface, borderColor = colors.outline) {
                        Column(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().height(8.dp)) {
                                Box(Modifier.weight(1f).fillMaxHeight().background(ElectricBlueDark))
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFF2BA27)))
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFED642E)))
                            }
                            Column(Modifier.padding(if (compact) 16.dp else 22.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Book, contentDescription = null,
                                        tint = colors.primary, modifier = Modifier.size(20.dp))
                                    Text("STUDY DESK  /  START HERE", style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                                }
                                Text("Bring your material in.", style = MaterialTheme.typography.headlineSmall,
                                    color = colors.onSurface, fontWeight = FontWeight.Bold)
                                Text("Build a study session from your own notes and files.",
                                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                Button(onClick = { viewModel.navigateTo("UPLOAD") },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlueDark, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("home_import_notes_cta")) {
                                    Text("Choose study material", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Column(Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Your progress", style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface, fontWeight = FontWeight.Bold)
                        if (userProfile == null) {
                            Text("Your progress will appear after your profile is available.",
                                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text("Semester progress", style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant)
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                            )
                            Text("${(userProfile?.semesterProgressPercent ?: 0).coerceIn(0, 100)}% complete",
                                style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text("${userProfile?.streakDays ?: 0} day streak  •  ${userProfile?.xpPoints ?: 0} XP  •  ${userProfile?.coins ?: 0} coins",
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Study tools", style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface, fontWeight = FontWeight.Bold)
                    val tools = listOf(
                        Triple("Notes", Icons.Default.Book, "SEARCH"),
                        Triple("Questions", Icons.Default.Folder, "QUESTION_BANK"),
                        Triple("Documents", Icons.Default.Storage, "UPLOAD"),
                        Triple("AI Tutor", Icons.Default.Psychology, "AI_CHAT"),
                        Triple("Flashcards", Icons.Default.AutoAwesome, "FLASHCARDS"),
                        Triple("Bookmarks", Icons.Default.Bookmark, "REVISION")
                    )
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val columns = when {
                            maxWidth >= 600.dp -> 3
                            maxWidth >= 240.dp -> 2
                            else -> 1
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (row in tools.chunked(columns)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    for (index in 0 until columns) {
                                        if (index < row.size) {
                                            val tool = row[index]
                                            QuickAccessTile(label = tool.first, icon = tool.second,
                                                containerColor = colors.primary, modifier = Modifier.weight(1f),
                                                onClick = { viewModel.navigateTo(tool.third) })
                                        } else Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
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

