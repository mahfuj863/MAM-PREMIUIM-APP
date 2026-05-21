package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ZenViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainDashboard(viewModel: ZenViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val profilePictureId by viewModel.profilePictureId.collectAsStateWithLifecycle()
    
    val hasCompletedSplash by viewModel.hasCompletedSplash.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkModeEnabled.collectAsStateWithLifecycle()

    // Dialog states
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showGoalBreakoutDialog by remember { mutableStateOf(false) }
    var activeEditingNote by remember { mutableStateOf<Note?>(null) }

    // Avatar map helper
    val avatarEmoji = when (profilePictureId) {
        1 -> "💻"
        2 -> "✨"
        3 -> "🐱"
        4 -> "🌿"
        5 -> "☁️"
        else -> "💻"
    }

    // 1. SPLASH SCREEN (Simple brand identity)
    if (!hasCompletedSplash) {
        SplashLayout()
    } 
    // 2. AUTHENTICATION & LOGIN SCREEN
    else if (!isLoggedIn) {
        LoginLayout(
            onLoginComplete = { email, name ->
                viewModel.loginUser(name, email)
                viewModel.fetchAiPlannerSuggestion()
            }
        )
    } 
    // 3. MAIN WORKSPACE APP SHELL
    else {
        Scaffold(
            bottomBar = {
                CustomBottomNavigation(
                    currentScreen = currentScreen,
                    onSelected = { viewModel.setScreen(it) }
                )
            },
            floatingActionButton = {
                if (currentScreen in listOf("Home", "Tasks", "Habits", "Notes")) {
                    FloatingActionButton(
                        onClick = {
                            when (currentScreen) {
                                "Home" -> showAddTaskDialog = true
                                "Tasks" -> showAddTaskDialog = true
                                "Habits" -> showAddHabitDialog = true
                                "Notes" -> showAddNoteDialog = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .testTag("fab_add")
                            .padding(bottom = 12.dp),
                        elevation = FloatingActionButtonDefaults.elevation(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Item",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                    }
                ) { targetScreen ->
                    when (targetScreen) {
                        "Home" -> HomeScreen(
                            viewModel = viewModel,
                            avatarEmoji = avatarEmoji,
                            onBreakGoalClicked = { showGoalBreakoutDialog = true },
                            onEditNoteClicked = { activeEditingNote = it }
                        )
                        "Tasks" -> TasksTab(
                            viewModel = viewModel,
                            onBreakGoalClicked = { showGoalBreakoutDialog = true }
                        )
                        "Habits" -> HabitsTab(
                            viewModel = viewModel
                        )
                        "Notes" -> NotesTab(
                            viewModel = viewModel,
                            onEditNoteClicked = { activeEditingNote = it }
                        )
                        "Chat" -> ChatTab(
                            viewModel = viewModel
                        )
                        "Calendar" -> CalendarTab(
                            viewModel = viewModel
                        )
                        "Pomodoro" -> PomodoroTab(
                            viewModel = viewModel
                        )
                        "Settings" -> SettingsTab(
                            viewModel = viewModel,
                            avatarEmoji = avatarEmoji
                        )
                    }
                }
            }
        }

        // --- DIALOGS ---
        if (showAddTaskDialog) {
            AddTaskDialog(
                onDismiss = { showAddTaskDialog = false },
                onAdd = { title, category, priority ->
                    viewModel.addTask(title, category, priority)
                    showAddTaskDialog = false
                    viewModel.fetchAiPlannerSuggestion()
                }
            )
        }

        if (showAddHabitDialog) {
            AddHabitDialog(
                onDismiss = { showAddHabitDialog = false },
                onAdd = { title, category ->
                    viewModel.addHabit(title, category)
                    showAddHabitDialog = false
                }
            )
        }

        if (showAddNoteDialog) {
            AddNoteDialog(
                note = null,
                onDismiss = { showAddNoteDialog = false },
                onSave = { title, content ->
                    viewModel.addNote(title, content)
                    showAddNoteDialog = false
                }
            )
        }

        if (activeEditingNote != null) {
            AddNoteDialog(
                note = activeEditingNote,
                onDismiss = { activeEditingNote = null },
                onSave = { title, content ->
                    val updatedNote = activeEditingNote!!.copy(title = title, content = content)
                    viewModel.updateNote(updatedNote)
                    activeEditingNote = null
                },
                onSummarize = {
                    viewModel.summarizeNote(it)
                },
                onDelete = {
                    viewModel.deleteNote(it)
                    activeEditingNote = null
                }
            )
        }

        if (showGoalBreakoutDialog) {
            GoalBreakoutDialog(
                onDismiss = { showGoalBreakoutDialog = false },
                onBreakout = { goalTitle, category ->
                    viewModel.breakGoalIntoTasks(goalTitle, category)
                    showGoalBreakoutDialog = false
                }
            )
        }
    }
}

// -------------------------------------------------------------
// 1. SPLASH SCREEN LAYOUT (Simple elegant brand identity)
// -------------------------------------------------------------
@Composable
fun SplashLayout() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Slate950, Slate900))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Emblem logo
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Brush.radialGradient(listOf(Indigo600, Color.Transparent)))
                    .border(2.dp, Indigo100.copy(alpha = 0.3f), RoundedCornerShape(32.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🧘",
                    fontSize = 44.sp,
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Text(
                text = "ZenPlan",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp
            )
            
            Text(
                text = "Your Intelligent Workspace",
                fontSize = 13.sp,
                color = Slate400,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(60.dp))
            
            // Loading indicator dot
            CircularProgressIndicator(
                color = Indigo100,
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp
            )
        }
    }
}

// -------------------------------------------------------------
// 2. LOGIN / SIGNUP SCREEN
// -------------------------------------------------------------
@Composable
fun LoginLayout(
    onLoginComplete: (String, String) -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    
    // Switch between Signup/Login simulation
    var isSignUpVibe by remember { mutableStateOf(false) }
    var showGoogleSigningInLoader by remember { mutableStateOf(false) }

    LaunchedEffect(showGoogleSigningInLoader) {
        if (showGoogleSigningInLoader) {
            kotlinx.coroutines.delay(1200) // Beautiful realistic simulator
            onLoginComplete("mahfujalom863@gmail.com", "Mahfuj Alom")
            showGoogleSigningInLoader = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Slate50, Color.White)))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showGoogleSigningInLoader) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = Indigo600)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Connecting with Google Secure ID...",
                    fontSize = 14.sp,
                    color = Slate500,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Circular Brand Emblem
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Indigo50),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🌸", fontSize = 34.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isSignUpVibe) "Create Workspace" else "Welcome Back",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )

                Text(
                    text = "Stay organized, every day",
                    fontSize = 14.sp,
                    color = Slate500,
                    modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
                )

                if (isSignUpVibe) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("What is your nickname?") },
                        placeholder = { Text("e.g. Mahfuj") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )
                }

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email Address") },
                    placeholder = { Text("name@workspace.com") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                )

                Button(
                    onClick = {
                        val finalName = if (nameInput.isNotBlank()) nameInput else "Mahfuj"
                        val finalEmail = if (emailInput.isNotBlank()) emailInput else "mahfujalom863@gmail.com"
                        onLoginComplete(finalEmail, finalName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = if (isSignUpVibe) "Sign Up" else "Log In",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // GOOGLE SIGN IN
                OutlinedButton(
                    onClick = { showGoogleSigningInLoader = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Slate200),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(text = "🔑", fontSize = 16.sp, modifier = Modifier.padding(end = 8.dp))
                        Text(
                            text = "Continue with Google",
                            color = Slate900,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                TextButton(
                    onClick = { isSignUpVibe = !isSignUpVibe }
                ) {
                    Text(
                        text = if (isSignUpVibe) "Already have an account? Log In" else "New to ZenPlan? Sign Up Free",
                        fontSize = 13.sp,
                        color = Indigo600,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. HOME SCREEN (The Control Center)
// -------------------------------------------------------------
@Composable
fun HomeScreen(
    viewModel: ZenViewModel,
    avatarEmoji: String,
    onBreakGoalClicked: () -> Unit,
    onEditNoteClicked: (Note) -> Unit
) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val aiSuggestion by viewModel.aiSuggestion.collectAsStateWithLifecycle()
    val isSuggestionLoading by viewModel.isSuggestionLoading.collectAsStateWithLifecycle()
    
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()

    // Derived states
    val completedTasksCount = remember(tasks) { tasks.count { it.isCompleted } }
    val totalTasksCount = remember(tasks) { tasks.size }
    
    val checkedHabitsCount = remember(habits) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        habits.count { it.lastCheckedDate == today }
    }
    val totalHabitsCount = remember(habits) { habits.size }
    
    val totalFocusTimeMinutes = remember(sessions) { sessions.sumOf { it.durationMinutes } }
    val formattedFocusTime = if (totalFocusTimeMinutes >= 60) {
        "${totalFocusTimeMinutes / 60}h ${totalFocusTimeMinutes % 60}m"
    } else {
        "${totalFocusTimeMinutes}m"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp)
    ) {
        // App Bar Header (M3 Standard)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = getFormattedTodayDate(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.outline,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        // Weather icon
                        Text(text = getWeatherEmoji(), fontSize = 12.sp)
                    }
                    Text(
                        text = "Good ${getTimeGreeting()}, $userName",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Quick Navigation Widgets Icons Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.setScreen("Calendar") },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = "Calendar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.setScreen("Settings") },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Text(
                            text = avatarEmoji,
                            fontSize = 20.sp
                        )
                    }
                }
            }
        }

        // Today Summary Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "📌 TODAY SUMMARY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.sp
                    )
                    
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Task Summary
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(text = "Tasks Left", fontSize = 10.sp, color = Slate400)
                            Text(
                                text = "$completedTasksCount/$totalTasksCount",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Habits Summary
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(text = "Habits Done", fontSize = 10.sp, color = Slate400)
                            Text(
                                text = "$checkedHabitsCount/$totalHabitsCount",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        // Focus Session Summary
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(text = "Focus Time", fontSize = 10.sp, color = Slate400)
                            Text(
                                text = formattedFocusTime,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Emerald500
                            )
                        }
                    }

                    // Progress visual Bar
                    Spacer(modifier = Modifier.height(16.dp))
                    val progressFraction = if (totalTasksCount > 0) completedTasksCount.toFloat() / totalTasksCount else 0.0f
                    LinearProgressIndicator(
                        progress = progressFraction,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        // AI PLANNER CARD
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "⚡", fontSize = 16.sp, modifier = Modifier.padding(end = 4.dp))
                            Text(
                                text = "AI DAILY PLANNER",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        IconButton(
                            onClick = { viewModel.fetchAiPlannerSuggestion() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            if (isSuggestionLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh Plan",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (aiSuggestion.contains("API Connection")) aiSuggestion else "\"$aiSuggestion\"",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { viewModel.fetchAiPlannerSuggestion() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Generate Plan", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // QUICK TASKS PREVIEW
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✅ TODAY'S MISSIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                TextButton(onClick = { viewModel.setScreen("Tasks") }) {
                    Text("View all", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        }

        val incompleteTasks = tasks.filter { !it.isCompleted }
        if (incompleteTasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("All caught up! Tap '+' to create tasks.", color = Slate400, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(incompleteTasks.take(3)) { task ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleTaskCompletion(task) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Pending",
                            tint = Slate200,
                            modifier = Modifier.size(24.dp)
                        )
                        
                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = task.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${task.category} • ${task.priority} Priority",
                                fontSize = 10.sp,
                                color = Slate400
                            )
                        }
                    }
                }
            }
        }

        // HABIT STREAK SNAPSHOT
        item {
            Text(
                text = "🔥 ACTIVE STREAKERS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Slate500,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (habits.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        Text("No active habits today. Add standard routines!", color = Slate400, fontSize = 11.sp)
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    habits.forEach { habit ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                            modifier = Modifier.width(130.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(text = getCategoryEmoji(habit.category), fontSize = 20.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = habit.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🔥", fontSize = 11.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "${habit.streak} days", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Orange500)
                                }
                            }
                        }
                    }
                }
            }
        }

        // START FOCUS TIMER BUTTON
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { viewModel.setScreen("Pomodoro") },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "⏱️", fontSize = 18.sp, modifier = Modifier.padding(end = 8.dp))
                    Text(text = "Start Focus Session", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 4. TASKS SCREEN
// -------------------------------------------------------------
@Composable
fun TasksTab(
    viewModel: ZenViewModel,
    onBreakGoalClicked: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    
    val filteredTasks = remember(tasks, searchQuery, selectedFilter) {
        tasks.filter { task ->
            val matchesQuery = task.title.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "Today" -> true // Handled simulated as today
                "Done" -> task.isCompleted
                "Pending" -> !task.isCompleted
                "High Priority" -> task.priority == "High"
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "COLLECTIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Tasks & Plan",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            IconButton(
                onClick = onBreakGoalClicked,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "AI Breakdown",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search task lists...") },
            leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = "Search icon") },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Filters Strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Pending", "Done", "High Priority").forEach { filterOpt ->
                val isSel = selectedFilter == filterOpt
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { selectedFilter = filterOpt }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filterOpt,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // List View
        if (filteredTasks.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "📭", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "No compatible tasks found.", color = Slate400, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(filteredTasks) { task ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.toggleTaskCompletion(task) }) {
                                Icon(
                                    imageVector = if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.CheckCircle,
                                    contentDescription = "Check",
                                    tint = if (task.isCompleted) Emerald500 else Slate200,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (task.isCompleted) Slate400 else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = task.category, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Slate500)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (task.priority == "High") Color(0xFFFEE2E2) else MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = task.priority,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (task.priority == "High") Color.Red else Slate500
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = { viewModel.deleteTask(task) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete",
                                    tint = Color.Red.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 5. HABIT TRACKER SCREEN
// -------------------------------------------------------------
@Composable
fun HabitsTab(
    viewModel: ZenViewModel
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    var selectedDayIndex by remember { mutableStateOf(4) } // Default Friday

    val weekdays = listOf(
        Pair("Mon", "22"),
        Pair("Tue", "23"),
        Pair("Wed", "24"),
        Pair("Thu", "25"),
        Pair("Fri", "26"),
        Pair("Sat", "27"),
        Pair("Sun", "28")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "ROUTINES Tracker",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.sp
        )
        Text(
            text = "Healthy Habits",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Week Calendar Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekdays.forEachIndexed { idx, pair ->
                val isSel = idx == selectedDayIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable { selectedDayIndex = idx }
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                ) {
                    Text(
                        text = pair.first,
                        fontSize = 10.sp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else Slate400,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pair.second,
                        fontSize = 14.sp,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (habits.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "🔥", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "No routines created. Tap '+' to add.", color = Slate400, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(habits) { habit ->
                    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    val isCheckedInToday = habit.lastCheckedDate == today

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = getCategoryEmoji(habit.category), fontSize = 20.sp)
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = habit.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = "🔥 Streak: ${habit.streak} days", fontSize = 10.sp, color = Orange500, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Horizontal checklist simulator for the week
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { viewModel.checkInHabit(habit) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCheckedInToday) Emerald500 else MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isCheckedInToday) "Checked ✔" else "Check In",
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                IconButton(onClick = { viewModel.deleteHabit(habit) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete Icon",
                                        tint = Color.Red.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 6. NOTES SCREEN
// -------------------------------------------------------------
@Composable
fun NotesTab(
    viewModel: ZenViewModel,
    onEditNoteClicked: (Note) -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    var searchNote by remember { mutableStateOf("") }

    val filteredNotes = remember(notes, searchNote) {
        notes.filter { it.title.contains(searchNote, ignoreCase = true) || it.content.contains(searchNote, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "KNOWLEDGE HUB",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.sp
        )
        Text(
            text = "Workspace Notes",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Search Notes
        OutlinedTextField(
            value = searchNote,
            onValueChange = { searchNote = it },
            placeholder = { Text("Search title or bullet content...") },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = "Search icon") },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredNotes.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "📝", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "No compatible notes registered. Press '+'", color = Slate400, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                items(filteredNotes) { note ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditNoteClicked(note) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "📄", fontSize = 18.sp)
                                if (note.summary.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Emerald500.copy(alpha = 0.1f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "AI SUMMED", color = Emerald500, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = note.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = note.content,
                                fontSize = 11.sp,
                                color = Slate500,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 7. POMODORO SCREEN
// -------------------------------------------------------------
@Composable
fun PomodoroTab(
    viewModel: ZenViewModel
) {
    val timerSecondsLeft by viewModel.timerSecondsLeft.collectAsStateWithLifecycle()
    val isTimerRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()
    val timerDurationMinutes by viewModel.timerDurationMinutes.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()

    val totalHoursToday = remember(sessions) {
        sessions.sumOf { it.durationMinutes }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            IconButton(onClick = { viewModel.setScreen("Home") }) {
                Icon(imageVector = Icons.Filled.Home, contentDescription = "Home", tint = Slate500)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "DEEP WORK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Pomodoro Timer",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        // Timer Dial Graphic
        Box(
            modifier = Modifier
                .size(240.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(6.dp, if (isTimerRunning) Emerald500 else MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTimerString(timerSecondsLeft),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isTimerRunning) "Focus Mode Active" else "State: Paused",
                    fontSize = 12.sp,
                    color = Slate500,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Durations selection
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(15, 25, 45).forEach { mins ->
                val isSel = mins == timerDurationMinutes
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.setTimerDuration(mins) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${mins}M",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Timer Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.toggleTimer() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isTimerRunning) Color.Red else Emerald500
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .width(110.dp)
                    .height(48.dp)
            ) {
                Text(text = if (isTimerRunning) "Pause" else "Start", color = Color.White, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { viewModel.resetTimer() },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier
                    .width(110.dp)
                    .height(48.dp)
            ) {
                Text(text = "Reset", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        // STATS CARD
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "📈 FOCUS SUMMARY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "Completed Sessions", fontSize = 11.sp, color = Slate400)
                        Text(text = "${sessions.size} Focus Units", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Slate900)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Total Focus Time", fontSize = 11.sp, color = Slate400)
                        Text(text = "${totalHoursToday} Minutes", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Emerald500)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 8. CALENDAR SCREEN
// -------------------------------------------------------------
@Composable
fun CalendarTab(
    viewModel: ZenViewModel
) {
    var selectedCalendarDay by remember { mutableStateOf(21) }
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()

    val currentMonthYear = "May 2026"
    // May starts on Friday, thus 4 prefix offset empty items
    val totalDaysInMay = 31

    val selectedDateFormat = remember(selectedCalendarDay) {
        "2026-05-$selectedCalendarDay" // formats simulated calendar date YYYY-MM-DD
    }

    // Filter tasks registered on this specific calendar day
    val scheduledTaskForSelectedDay = remember(tasks, selectedCalendarDay) {
        tasks // matches simulated task records, standardizing today dates
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.setScreen("Home") }) {
                Icon(imageVector = Icons.Filled.Home, contentDescription = "Home", tint = Slate500)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "TIME LOCK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Google Calendar Workspace",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Month Selector Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentMonthYear,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Mon Tue Wed Thu Fri Sat Sun headings
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = Slate400,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Days Grid Calendar
        Column {
            var dayCounter = 1
            var leadEmptyCounter = 4 // May 2026 starts on Friday offset
            
            for (row in 0..5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (col in 0..6) {
                        if (leadEmptyCounter > 0) {
                            Box(modifier = Modifier.size(36.dp))
                            leadEmptyCounter--
                        } else if (dayCounter <= totalDaysInMay) {
                            val activeDayValue = dayCounter
                            val isSel = activeDayValue == selectedCalendarDay
                            
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { selectedCalendarDay = activeDayValue }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$activeDayValue",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            dayCounter++
                        } else {
                            Box(modifier = Modifier.size(36.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Selected Events List Header
        Text(
            text = "📅 PLANNER AGENDA ON MAY $selectedCalendarDay",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            if (scheduledTaskForSelectedDay.isEmpty()) {
                item {
                    Text(
                        text = "No events slotted for this day. Free schedule!",
                        fontSize = 12.sp,
                        color = Slate400,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(scheduledTaskForSelectedDay) { task ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .size(10.dp)
                                    .background(if (task.isCompleted) Emerald500 else Orange500)
                            )
                            
                            Spacer(modifier = Modifier.width(14.dp))

                            Text(
                                text = task.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 9. AI PERSONAL ASSISTANT TAB / SCREEN (Chat, chips, weekly analytics)
// -------------------------------------------------------------
@Composable
fun ChatTab(
    viewModel: ZenViewModel
) {
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    
    val weeklyReport by viewModel.weeklyAiReport.collectAsStateWithLifecycle()
    val isWeeklyReportLoading by viewModel.isWeeklyReportLoading.collectAsStateWithLifecycle()

    var textInputState by remember { mutableStateOf("") }
    
    // Toggle between traditional chat tab and weekly planner report panel
    var chatOrReportToggleState by remember { mutableStateOf("Chat") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "INTELLIGENCE ENGINE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "AI Personal Coach",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Quick reset chat history
            IconButton(
                onClick = { viewModel.clearChat() },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Clear Chat",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Mode toggler button row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { chatOrReportToggleState = "Chat" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (chatOrReportToggleState == "Chat") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Copilot Chat",
                    color = if (chatOrReportToggleState == "Chat") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { chatOrReportToggleState = "Report" },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (chatOrReportToggleState == "Report") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Weekly AI Report",
                    color = if (chatOrReportToggleState == "Report") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (chatOrReportToggleState == "Chat") {
            // Chat Message list View
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                reverseLayout = true
            ) {
                if (isChatLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth(0.85f)
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = "ZenCoach is writing advice...", fontSize = 12.sp, color = Slate500)
                                }
                            }
                        }
                    }
                }

                // Convert state list for correct display order
                val visibleMessages = chatMessages.sortedByDescending { it.timestamp }

                items(visibleMessages) { msg ->
                    val isUser = msg.sender == "user"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Card(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 2.dp,
                                bottomEnd = if (isUser) 2.dp else 16.dp
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ),
                            border = if (!isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)) else null,
                            modifier = Modifier.fillMaxWidth(0.82f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = if (isUser) "Me" else "ZenCoach (Gemini)",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUser) Color.White.copy(alpha = 0.7f) else Slate400,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                                Text(
                                    text = msg.content,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (chatMessages.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp)
                        ) {
                            Text(text = "🤖", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Ask your ZenCoach anything. E.g. 'Plan my tasks' or 'Recommend deep-focus tips.'",
                                color = Slate400,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            }

            // Chat command Quick Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Plan my day ⚡",
                    "Summarize tasks 📋",
                    "Break goal milestones 🎯",
                    "Suggest focus routine 🧘"
                ).forEach { chipText ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                viewModel.sendChatMessage(chipText)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text = chipText, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textInputState,
                    onValueChange = { textInputState = it },
                    placeholder = { Text("Ask Gemini anything...") },
                    singleLine = true,
                    shape = RoundedCornerShape(100.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (textInputState.isNotBlank()) {
                            viewModel.sendChatMessage(textInputState)
                            textInputState = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = "Send Message",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } 
        
        // WEEKLY PLANNER PERFORMANCE REPORT
        else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "📊 PREMIUM ANALYTICS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Weekly AI Performance Report",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ZenCoach compiles your historical statistics of checked habits, focus logs, and completed tasks to generate growth metrics.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = { viewModel.generateWeeklyReport() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isWeeklyReportLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                            } else {
                                Text("Generate Weekly AI Report", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (weeklyReport.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "👑", fontSize = 18.sp, modifier = Modifier.padding(end = 6.dp))
                                Text(
                                    text = "LIVE PERFORMANCE METRICS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                text = weeklyReport,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No report generated yet. Tap the button above to analyze your work.",
                            color = Slate400,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 10. SETTINGS & PROFILE SCREEN
// -------------------------------------------------------------
@Composable
fun SettingsTab(
    viewModel: ZenViewModel,
    avatarEmoji: String
) {
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val selectedAvatarId by viewModel.profilePictureId.collectAsStateWithLifecycle()
    
    val isDarkMode by viewModel.isDarkModeEnabled.collectAsStateWithLifecycle()
    val isNotificationsEnabled by viewModel.isNotificationsEnabled.collectAsStateWithLifecycle()

    val isGoogleCalendarSynced by viewModel.isGoogleCalendarSynced.collectAsStateWithLifecycle()
    val isGoogleSheetsSynced by viewModel.isGoogleSheetsSynced.collectAsStateWithLifecycle()
    val isGoogleDocsSynced by viewModel.isGoogleDocsSynced.collectAsStateWithLifecycle()
    val googleLogs by viewModel.googleLogList.collectAsStateWithLifecycle()
    val isGoogleLoading by viewModel.isGoogleLoading.collectAsStateWithLifecycle()

    var editingProfileName by remember { mutableStateOf(userName) }
    var editingProfileEmail by remember { mutableStateOf(userEmail) }
    var showEditProfileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 44.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.setScreen("Home") }) {
                Icon(imageVector = Icons.Filled.Home, contentDescription = "Back", tint = Slate500)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "APP CONFIGURATION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Control Center Panel",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Profile Details Row Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = avatarEmoji, fontSize = 32.sp)
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = userName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = userEmail,
                                fontSize = 11.sp,
                                color = Slate400
                            )
                        }
                    }

                    Button(
                        onClick = {
                            editingProfileName = userName
                            editingProfileEmail = userEmail
                            showEditProfileDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(text = "Edit Profile", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }

                // Avatar Quick Picker Row
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Change Avatar Theme:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate400)
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val avatarEmojisList = listOf("💻", "✨", "🐱", "🌿", "☁️")
                    avatarEmojisList.forEachIndexed { i, emj ->
                        val avatarId = i + 1
                        val isSelected = selectedAvatarId == avatarId
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    viewModel.setProfilePicture(avatarId)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emj, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Preference Settings Row List
        Text(
            text = "⚙️ PERSONALIZATION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                // Notifications switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🔔", fontSize = 16.sp, modifier = Modifier.padding(end = 12.dp))
                        Text(text = "App Notification Alerts", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isNotificationsEnabled,
                        onCheckedChange = { viewModel.toggleNotifications() }
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                // Dark Theme switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🌗", fontSize = 16.sp, modifier = Modifier.padding(end = 12.dp))
                        Text(text = "Comfort Dark Theme Layout", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // GOOGLE WORKSPACE SYSTEM INTEGRATIONS
        Text(
            text = "🌿 GOOGLE WORKSPACE CLOUD CONNECT",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Slate500,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Sync items seamlessly to calendar databases, documents, and spread sheets.",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Slate400,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                if (isGoogleLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Contacting Google cloud portals...", fontSize = 12.sp, color = Indigo600)
                    }
                }

                // Google calendar toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📅 Google Calendar Auto Sync", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { viewModel.toggleGoogleCalendar() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGoogleCalendarSynced) Emerald500 else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isGoogleCalendarSynced) "Connected ✔" else "Synchronize",
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sheets tracker toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📊 Google Sheets Stats Backup", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { viewModel.toggleGoogleSheets() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGoogleSheetsSynced) Emerald500 else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isGoogleSheetsSynced) "Backing up ✔" else "Export Live",
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Docs exporter toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📝 Google Docs Note Exporter", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { viewModel.toggleGoogleDocs() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGoogleDocsSynced) Emerald500 else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isGoogleDocsSynced) "Ready ✔" else "Connect Docs",
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // TRANSACTION LOGS SCREEN COMPONENT BELOW (requested logs sync view!)
                Spacer(modifier = Modifier.height(18.dp))
                Text(text = "💼 Workspace Integration Log history:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate400)
                Spacer(modifier = Modifier.height(8.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(10.dp)
                            .height(100.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        googleLogs.forEach { logItem ->
                            Text(
                                text = logItem,
                                fontSize = 10.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = Slate500,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // SIGN OUT BUTTON
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { viewModel.logoutUser() },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(text = "Log out from ZenPlan", color = Color.Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }

    // Edit profile credentials dialog box
    if (showEditProfileDialog) {
        Dialog(onDismissRequest = { showEditProfileDialog = false }) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "Sync Credentials", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Slate900)

                    OutlinedTextField(
                        value = editingProfileName,
                        onValueChange = { editingProfileName = it },
                        label = { Text("Display Name") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editingProfileEmail,
                        onValueChange = { editingProfileEmail = it },
                        label = { Text("Email Address") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel", color = Slate500) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (editingProfileName.isNotBlank() && editingProfileEmail.isNotBlank()) {
                                    viewModel.updateUserProfile(editingProfileName, editingProfileEmail, selectedAvatarId)
                                }
                                showEditProfileDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Plan", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// REUSABLE CUSTOM NAVIGATION BAR (M3 VIBE)
// -------------------------------------------------------------
@Composable
fun CustomBottomNavigation(
    currentScreen: String,
    onSelected: (String) -> Unit
) {
    val menuItems = listOf(
        Triple("Home", Icons.Filled.Home, "Today"),
        Triple("Tasks", Icons.Filled.List, "Tasks"),
        Triple("Habits", Icons.Filled.Favorite, "Habits"),
        Triple("Notes", Icons.Filled.Edit, "Notes"),
        Triple("Chat", Icons.Filled.Send, "Copilot")
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            menuItems.forEach { (route, icon, label) ->
                val isSelected = currentScreen == route
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSelected(route) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else Slate400,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Slate400,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SEPARATE UTILITY DIALOGS & CUSTOM COMPOSABLES
// -------------------------------------------------------------
@Composable
fun GoalBreakoutDialog(
    onDismiss: () -> Unit,
    onBreakout: (String, String) -> Unit
) {
    var goalTitle by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Work") }
    val categories = listOf("Work", "Personal", "Health", "AI Planned")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Goal Breakdown",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Text(
                    text = "Provide your objective (e.g. 'Build landing page' or 'Publish tech review'), and Gemini AI will parse 3 key actionable sub-tasks directly into your collector.",
                    fontSize = 11.sp,
                    color = Slate500,
                    lineHeight = 15.sp
                )

                OutlinedTextField(
                    value = goalTitle,
                    onValueChange = { goalTitle = it },
                    label = { Text("E.g. Launch Flutter App") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isCatSel = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (isCatSel) Indigo600 else Slate50)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 10.sp,
                                color = if (isCatSel) Color.White else Slate500,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Slate500) }
                    Button(
                        onClick = { if (goalTitle.isNotBlank()) onBreakout(goalTitle, selectedCategory) },
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Breakdown with AI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Work") }
    var selectedPriority by remember { mutableStateOf("Medium") }

    val categories = listOf("Work", "Personal", "Health", "AI Planned")
    val priorities = listOf("High", "Medium", "Low")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().testTag("add_task_dialog_container"),
            border = BorderStroke(1.dp, Slate200)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New Planner Task", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Slate900)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What needs to be done?") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )

                Text("Category", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isCatSel = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (isCatSel) Indigo600 else Slate50)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(text = cat, fontSize = 10.sp, color = if (isCatSel) Color.White else Slate500, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Text("Priority Level", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    priorities.forEach { prio ->
                        val isPrioSel = selectedPriority == prio
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (isPrioSel) Indigo600 else Slate50)
                                .clickable { selectedPriority = prio }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(text = prio, fontSize = 10.sp, color = if (isPrioSel) Color.White else Slate500, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Slate500) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { if (title.isNotBlank()) onAdd(title, selectedCategory, selectedPriority) },
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_task_button")
                    ) {
                        Text("Add Task", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Health") }
    val categories = listOf("Health", "Productivity", "Mindfulness", "Finance")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New Habit Ritual", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Slate900)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("E.g. Daily Meditation, Drink 3L Water") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category Focus", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Slate500)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isCatSel = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (isCatSel) Indigo600 else Slate50)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(text = cat, fontSize = 10.sp, color = if (isCatSel) Color.White else Slate500, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Slate500) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { if (title.isNotBlank()) onAdd(title, selectedCategory) },
                        colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Add Habit", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddNoteDialog(
    note: Note?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onSummarize: ((Note) -> Unit)? = null,
    onDelete: ((Note) -> Unit)? = null
) {
    var title by remember { mutableStateOf(note?.title ?: "") }
    var content by remember { mutableStateOf(note?.content ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Slate200),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (note == null) "New Workspace Note" else "Edit Workspace Note",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Document Title") },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Write content body...") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Indigo600),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                )

                if (note != null && note.summary.isNotEmpty()) {
                    Text(
                        text = "✨ AI SUMMARY:",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Indigo600,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = note.summary,
                        fontSize = 11.sp,
                        color = Slate500,
                        lineHeight = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Slate50)
                            .padding(10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (note != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (onSummarize != null) {
                                Button(
                                    onClick = { onSummarize(note) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Indigo900),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text("Summarize with AI", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (onDelete != null) {
                                IconButton(onClick = { onDelete(note) }) {
                                    Icon(imageVector = Icons.Filled.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.5f))
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.size(24.dp))
                    }

                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = Slate500) }
                        Button(
                            onClick = { if (title.isNotBlank()) onSave(title, content) },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save Note", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// HELPER INTERNAL CONSTRUCTS
// -------------------------------------------------------------
fun getFormattedTodayDate(): String {
    val sdf = SimpleDateFormat("EEEE, dd MMMM", Locale.getDefault())
    return sdf.format(Date()).uppercase()
}

fun getTimeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..21 -> "Evening"
        else -> "Night"
    }
}

fun getWeatherEmoji(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 6..16 -> "☀️ 78°F"
        in 17..20 -> "🌦️ 68°F"
        else -> "🌌 62°F"
    }
}

fun formatTimerString(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}

fun getCategoryEmoji(category: String): String {
    return when (category.lowercase()) {
        "work" -> "💼"
        "personal" -> "🧘"
        "health" -> "💧"
        "productivity" -> "💪"
        "mindfulness" -> "🌸"
        "finance" -> "💵"
        else -> "🌟"
    }
}
