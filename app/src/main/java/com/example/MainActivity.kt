package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.data.local.AppDatabase
import com.example.ui.viewmodel.StudySessionViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.components.StudyNavigationDrawer
import com.example.ui.components.studyDockRoutes
import kotlinx.coroutines.launch
import com.example.ui.components.BottomNavBar
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.CareerHubScreen
import com.example.ui.screens.DashboardAnalyticsScreen
import com.example.ui.screens.ExamModeScreen
import com.example.ui.screens.FlashcardsScreen
import com.example.ui.screens.GamificationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuestionPaperBankScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RevisionPlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.screens.SmartSearchScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.screens.UploadNotesScreen
import com.example.ui.theme.BgDark
import com.example.ui.theme.StudyMateTheme
import com.example.ui.viewmodel.StudyViewModel

import com.example.ui.screens.LoginScreen
import com.example.ui.screens.SignUpScreen
import com.example.ui.viewmodel.AuthViewModel

import com.example.utils.StudyNotificationManager
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val studySessions: StudySessionViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ensure Firebase App is initialized
        try {
            if (com.google.firebase.FirebaseApp.getApps(this).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(this)
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Firebase init warning: ${e.message}")
        }

        // Initialize StudyMate AI Notification Channels and Manager
        val notificationManager = StudyNotificationManager.getInstance(this)

        // Request notification permissions for Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        setContent {
            val ownerUid by authViewModel.storageOwnerUid.collectAsState()
            var showLegacyNotice by rememberSaveable {
                mutableStateOf(getDatabasePath(AppDatabase.LEGACY_SHARED_DATABASE).exists())
            }
            key(ownerUid) {
            val viewModel = remember(ownerUid) { studySessions.model(application, ownerUid) }
            val themeMode by viewModel.themeMode.collectAsState()

            val currentScreen by viewModel.currentScreen.collectAsState()
            StudyMateTheme(themeMode = themeMode, immersiveLogin = currentScreen == "LOGIN") {
                val bg = androidx.compose.material3.MaterialTheme.colorScheme.background
                if (showLegacyNotice) {
                    AlertDialog(
                        onDismissRequest = { showLegacyNotice = false },
                        title = { Text("Your old study data is preserved") },
                        text = { Text("This update keeps each account's study workspace separate. Older unassigned data stays untouched on this device. It is not automatically imported into a new account.") },
                        confirmButton = { TextButton(onClick = { showLegacyNotice = false }) { Text("Continue") } },
                    )
                }

                val drawer = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val openDrawer: () -> Unit = { scope.launch { drawer.open() } }
                var compact by remember(currentScreen) { mutableStateOf(false) }
                val threshold = with(LocalDensity.current) { 24.dp.toPx() }
                val scrollObserver = remember(currentScreen, threshold) {
                    object : NestedScrollConnection {
                        private var travel = 0f
                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            if (consumed.y == 0f) return Offset.Zero
                            if (consumed.y * travel < 0f) travel = 0f
                            travel += consumed.y
                            if (kotlin.math.abs(travel) >= threshold) {
                                compact = travel < 0f
                                travel = 0f
                            }
                            // Observe, never steal scroll from the active screen.
                            return Offset.Zero
                        }
                    }
                }
                BackHandler(enabled = drawer.isOpen || currentScreen !in setOf("HOME", "SPLASH")) {
                    if (drawer.isOpen) scope.launch { drawer.close() }
                    else viewModel.navigateBack()
                }
                StudyNavigationDrawer(
                    drawerState = drawer,
                    onClose = { scope.launch { drawer.close() } },
                    currentScreen = currentScreen,
                    onNavigate = { route ->
                        scope.launch {
                            drawer.close()
                            viewModel.navigateTo(route)
                        }
                    }
                ) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bg),
                    contentWindowInsets = if (currentScreen == "LOGIN") WindowInsets(0, 0, 0, 0)
                        else ScaffoldDefaults.contentWindowInsets,
                    bottomBar = {
                        // Show bottom nav on main navigation screens
                        if (currentScreen in studyDockRoutes) {
                            BottomNavBar(
                                currentScreen = currentScreen,
                                onNavigate = { viewModel.navigateTo(it) },
                                compact = compact,
                                onOpenDrawer = openDrawer
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(bg)
                            .nestedScroll(scrollObserver)
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                 scaleIn(initialScale = 0.96f, animationSpec = tween(280, easing = FastOutSlowInEasing)) +
                                 slideInHorizontally(initialOffsetX = { it / 8 }, animationSpec = tween(280, easing = FastOutSlowInEasing)))
                                    .togetherWith(
                                        fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        scaleOut(targetScale = 0.98f, animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(targetOffsetX = { -it / 8 }, animationSpec = tween(220, easing = FastOutSlowInEasing))
                                    )
                            },
                            label = "screenTransition"
                        ) { screen ->
                            when (screen) {
                                "SPLASH" -> SplashScreen(onSplashComplete = { viewModel.navigateTo("HOME") })
                                "HOME" -> HomeScreen(viewModel = viewModel, compactNavigation = compact, onOpenDrawer = openDrawer)
                                "QUESTION_BANK" -> QuestionPaperBankScreen(viewModel = viewModel)
                                "CAREER_HUB" -> CareerHubScreen(viewModel = viewModel, authViewModel = authViewModel)
                                "SUBJECT_DETAIL" -> SubjectDetailScreen(viewModel = viewModel)
                                "UPLOAD" -> UploadNotesScreen(viewModel = viewModel)
                                "AI_CHAT" -> AiChatScreen(viewModel = viewModel)
                                "EXAM_MODE" -> ExamModeScreen(viewModel = viewModel)
                                "QUIZ" -> QuizScreen(viewModel = viewModel)
                                "FLASHCARDS" -> FlashcardsScreen(viewModel = viewModel)
                                "REVISION" -> RevisionPlannerScreen(viewModel = viewModel)
                                "ANALYTICS" -> DashboardAnalyticsScreen(viewModel = viewModel)
                                "GAMIFICATION" -> GamificationScreen(viewModel = viewModel)
                                "SEARCH" -> SmartSearchScreen(viewModel = viewModel)
                                "PROFILE" -> ProfileScreen(viewModel = viewModel, authViewModel = authViewModel)
                                "SETTINGS" -> SettingsScreen(viewModel = viewModel)
                                "NOTIFICATIONS" -> com.example.ui.screens.NotificationsScreen(viewModel = viewModel)
                                "LOGIN" -> LoginScreen(authViewModel = authViewModel, studyViewModel = viewModel)
                                "SIGNUP" -> SignUpScreen(authViewModel = authViewModel, studyViewModel = viewModel)
                                else -> HomeScreen(viewModel = viewModel, compactNavigation = compact, onOpenDrawer = openDrawer)
                            }
                        }
                    }
                }
                }
            }
            }
        }
    }
}
