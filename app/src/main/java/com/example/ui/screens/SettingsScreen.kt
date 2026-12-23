package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.remote.OpenRouterFreeClient
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.theme.BgDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceDark
import com.example.ui.viewmodel.StudyViewModel

import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.platform.LocalContext
import com.example.utils.StudyNotificationManager

@Composable
fun SettingsScreen(
    viewModel: StudyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationManager = remember { StudyNotificationManager.getInstance(context) }
    val profile = viewModel.userProfile.collectAsState().value
    val currentThemeMode by viewModel.themeMode.collectAsState()

    var selectedAccent by remember(profile) { mutableStateOf(profile?.accentColorHex ?: "#3B82F6") }
    var selectedLanguage by remember(profile) { mutableStateOf(profile?.selectedLanguage ?: "English") }
    val selectedModel = OpenRouterFreeClient.MODEL
    val colors = MaterialTheme.colorScheme
    val freeEnabled by OpenRouterFreeClient.enabled.collectAsState()
    var keyInput by remember { mutableStateOf("") }
    var keyNotice by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo("HOME") },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = colors.onSurface)
                    }

                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Profile Card (Reference Design)
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.navigateTo("PROFILE") },
                    cornerRadius = 16.dp,
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant)
                                    .border(1.dp, colors.outline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Person,
                                    contentDescription = "User",
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = profile?.name?.ifBlank { "Kabeesh N" } ?: "Kabeesh N",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "kabeeshn@gmail.com",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Text(
                            text = ">",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Display Theme & Eye Care Switcher
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = "Theme",
                                tint = ElectricBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Display Theme & Eye Care",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Toggle theme mode to reduce eye strain during late-night study sessions or switch to daylight mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        val themeOptions = listOf(
                            Triple("DARK", "🌙 Dark Mode (OLED)", "Deep black canvas for late-night study & eye care"),
                            Triple("LIGHT", "☀️ Light Mode (Daylight)", "High contrast light mode for daytime study"),
                            Triple("SYSTEM", "📱 System Default", "Follows device system settings automatically")
                        )

                        themeOptions.forEach { (mode, title, desc) ->
                            val isSelected = currentThemeMode == mode
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) ElectricBlue.copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) ElectricBlue else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.setThemeMode(mode) }
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(ElectricBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Accent Color Picker
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ColorLens, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Primary Accent Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            ColorSwatchPill("#3B82F6", Color(0xFF3B82F6), "Electric Blue", selectedAccent == "#3B82F6") {
                                selectedAccent = "#3B82F6"
                                viewModel.updateSettings(selectedAccent, selectedLanguage, selectedModel)
                            }
                            ColorSwatchPill("#10B981", Color(0xFF10B981), "Emerald", selectedAccent == "#10B981") {
                                selectedAccent = "#10B981"
                                viewModel.updateSettings(selectedAccent, selectedLanguage, selectedModel)
                            }
                            ColorSwatchPill("#8B5CF6", Color(0xFF8B5CF6), "Cyber Purple", selectedAccent == "#8B5CF6") {
                                selectedAccent = "#8B5CF6"
                                viewModel.updateSettings(selectedAccent, selectedLanguage, selectedModel)
                            }
                            ColorSwatchPill("#F59E0B", Color(0xFFF59E0B), "Amber", selectedAccent == "#F59E0B") {
                                selectedAccent = "#F59E0B"
                                viewModel.updateSettings(selectedAccent, selectedLanguage, selectedModel)
                            }
                        }
                    }
                }
            }

            // Language Selector
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Explanation Language", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val langs = listOf("English", "Tamil", "Tanglish")
                            langs.forEach { lang ->
                                val isSel = selectedLanguage == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) ElectricBlue else colors.background)
                                        .clickable {
                                            selectedLanguage = lang
                                            viewModel.updateSettings(selectedAccent, selectedLanguage, selectedModel)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSel) colors.onSurface else colors.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Explicit opt-in free-only AI
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), backgroundColor = colors.surface, borderColor = colors.outline) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Free AI", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Text("Llama 3.3 via OpenRouter. No paid fallback. When enabled, your questions and relevant study text are sent to the provider; do not share sensitive material.",
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Text(if (freeEnabled) "Enabled for this session • connection not verified" else "Offline • no API key",
                            color = colors.onSurface, style = MaterialTheme.typography.labelMedium)
                        OutlinedTextField(
                            value = keyInput, onValueChange = { keyInput = it },
                            label = { Text("OpenRouter API key") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            keyNotice = if (OpenRouterFreeClient.configureSession(keyInput)) "Free AI enabled for this session." else "Enter a valid key."
                            keyInput = ""
                        }, enabled = keyInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                            Text("Enable free AI")
                        }
                        if (freeEnabled) OutlinedButton(onClick = {
                            OpenRouterFreeClient.clearSession()
                            keyInput = ""
                            keyNotice = "Free AI disabled."
                        }, modifier = Modifier.fillMaxWidth()) { Text("Disable free AI") }
                        if (keyNotice.isNotBlank()) Text(keyNotice, color = colors.onSurfaceVariant)
                        Text("Key remains only in memory until the app process ends. Notes and stored materials are usable offline.",
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // StudyMate AI Notification Branding & Test Suite Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("StudyMate AI Branding & Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Status bar notifications use the official StudyMate monochrome 'S' lightning logo and Electric Blue theme.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Test Notification Buttons
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElectricBlue.copy(alpha = 0.15f))
                                        .border(1.dp, ElectricBlue, RoundedCornerShape(10.dp))
                                        .clickable { notificationManager.sendAiNotification() }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🤖 AI Insight", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElectricBlue.copy(alpha = 0.15f))
                                        .border(1.dp, ElectricBlue, RoundedCornerShape(10.dp))
                                        .clickable { notificationManager.sendStreakReminderNotification(14) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🔥 Streak Alert", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElectricBlue.copy(alpha = 0.15f))
                                        .border(1.dp, ElectricBlue, RoundedCornerShape(10.dp))
                                        .clickable { notificationManager.sendExamReminderNotification("Computer Networks", "IA-2 Test", "Tomorrow 9 AM") }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📝 Exam Alert", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElectricBlue.copy(alpha = 0.15f))
                                        .border(1.dp, ElectricBlue, RoundedCornerShape(10.dp))
                                        .clickable { notificationManager.sendAchievementNotification() }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🏆 Level Up XP", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ElectricBlue)
                                    .clickable { notificationManager.triggerAllBrandedNotifications() }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Send Full StudyMate AI Notification Suite",
                                    color = Color.Black,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }

            // About StudyMate AI Branding Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface,
                    borderColor = colors.outline
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.background)
                                .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_lightning_s_logo),
                                contentDescription = "StudyMate AI Logo",
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text("StudyMate AI v1.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                            Text("LEARN • FOCUS • ACHIEVE", style = MaterialTheme.typography.bodySmall, color = ElectricBlue, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Free-first study workspace", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ColorSwatchPill(hex: String, color: Color, label: String, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(if (isSelected) 3.dp else 0.dp, colors.onSurface, CircleShape)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, fontSize = 10.sp, color = colors.onSurfaceVariant)
    }
}
