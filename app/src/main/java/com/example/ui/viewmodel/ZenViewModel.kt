package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.*
import com.example.data.db.AppDatabase
import com.example.data.repository.ZenRepository
import com.example.data.network.GeminiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ZenViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ZenRepository

    // Current screen Navigation State
    private val _currentScreen = MutableStateFlow("Home")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    // Theme and notifications
    private val _isDarkModeEnabled = MutableStateFlow(false)
    val isDarkModeEnabled: StateFlow<Boolean> = _isDarkModeEnabled.asStateFlow()

    private val _isNotificationsEnabled = MutableStateFlow(true)
    val isNotificationsEnabled: StateFlow<Boolean> = _isNotificationsEnabled.asStateFlow()

    // Google Integrations State
    private val _isGoogleCalendarSynced = MutableStateFlow(false)
    val isGoogleCalendarSynced: StateFlow<Boolean> = _isGoogleCalendarSynced.asStateFlow()

    private val _isGoogleSheetsSynced = MutableStateFlow(false)
    val isGoogleSheetsSynced: StateFlow<Boolean> = _isGoogleSheetsSynced.asStateFlow()

    private val _isGoogleDocsSynced = MutableStateFlow(false)
    val isGoogleDocsSynced: StateFlow<Boolean> = _isGoogleDocsSynced.asStateFlow()

    private val _googleLogList = MutableStateFlow<List<String>>(listOf("Google Workspace Ready for Integration."))
    val googleLogList: StateFlow<List<String>> = _googleLogList.asStateFlow()

    private val _isGoogleLoading = MutableStateFlow(false)
    val isGoogleLoading: StateFlow<Boolean> = _isGoogleLoading.asStateFlow()

    // Profile details (Name is already _userName)
    private val _userEmail = MutableStateFlow("mahfujalom863@gmail.com")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _profilePictureId = MutableStateFlow(1) // 1: Nerd, 2: Sparkle, 3: Neko, 4: Leaf, 5: Cloud
    val profilePictureId: StateFlow<Int> = _profilePictureId.asStateFlow()

    // Splash and Auth Flags
    private val _hasCompletedSplash = MutableStateFlow(false)
    val hasCompletedSplash: StateFlow<Boolean> = _hasCompletedSplash.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // Weekly Report
    private val _weeklyAiReport = MutableStateFlow("")
    val weeklyAiReport: StateFlow<String> = _weeklyAiReport.asStateFlow()

    private val _isWeeklyReportLoading = MutableStateFlow(false)
    val isWeeklyReportLoading: StateFlow<Boolean> = _isWeeklyReportLoading.asStateFlow()

    // UI state
    val tasks: StateFlow<List<Task>>
    val habits: StateFlow<List<Habit>>
    val notes: StateFlow<List<Note>>
    val sessions: StateFlow<List<FocusSession>>
    val chatMessages: StateFlow<List<ChatMessage>>

    // AI suggestions and loading indicator states
    private val _aiSuggestion = MutableStateFlow("Tap 'Refresh Plan' to have your AI assistant suggest your optimal deep work sequence.")
    val aiSuggestion: StateFlow<String> = _aiSuggestion.asStateFlow()

    private val _isSuggestionLoading = MutableStateFlow(false)
    val isSuggestionLoading: StateFlow<Boolean> = _isSuggestionLoading.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // Pomodoro Timer State
    private val _timerSecondsLeft = MutableStateFlow(1500) // 25 Minutes Default
    val timerSecondsLeft: StateFlow<Int> = _timerSecondsLeft.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _timerDurationMinutes = MutableStateFlow(25)
    val timerDurationMinutes: StateFlow<Int> = _timerDurationMinutes.asStateFlow()

    private var timerJob: Job? = null

    // User Profile Customize Vibe
    private val _userName = MutableStateFlow("Designer")
    val userName: StateFlow<String> = _userName.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ZenRepository(
            db.taskDao(),
            db.habitDao(),
            db.noteDao(),
            db.focusSessionDao(),
            db.chatMessageDao()
        )

        tasks = repository.allTasks.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        habits = repository.allHabits.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        notes = repository.allNotes.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        sessions = repository.allSessions.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        chatMessages = repository.allMessages.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Initial fetch of AI suggestion
        fetchAiPlannerSuggestion()

        // Splash screen simulation - finishes after 2 seconds
        viewModelScope.launch {
            delay(2000)
            _hasCompletedSplash.value = true
        }
    }

    fun setScreen(screenName: String) {
        _currentScreen.value = screenName
    }

    fun setUserName(name: String) {
        _userName.value = name
    }

    // Tasks CRUD
    fun addTask(title: String, category: String, priority: String, date: String = getTodayDate()) {
        viewModelScope.launch {
            repository.insertTask(Task(title = title, category = category, priority = priority, date = date))
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    // Habits check-in with streak logic
    fun addHabit(title: String, category: String) {
        viewModelScope.launch {
            repository.insertHabit(Habit(title = title, category = category))
        }
    }

    fun checkInHabit(habit: Habit) {
        viewModelScope.launch {
            val today = getTodayDate()
            val yesterday = getYesterdayDate()

            if (habit.lastCheckedDate == today) {
                // Already checked in today, let's allow undoing it for great UX!
                val updatedHabit = habit.copy(
                    streak = (habit.streak - 1).coerceAtLeast(0),
                    lastCheckedDate = null
                )
                repository.updateHabit(updatedHabit)
                return@launch
            }

            val newStreak = when (habit.lastCheckedDate) {
                yesterday -> habit.streak + 1
                null, "" -> 1
                else -> {
                    // Missed days, reset to 1
                    1
                }
            }

            val updatedHabit = habit.copy(
                streak = newStreak,
                lastCheckedDate = today
            )
            repository.updateHabit(updatedHabit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    // Notes CRUD
    fun addNote(title: String, content: String) {
        viewModelScope.launch {
            repository.insertNote(Note(title = title, content = content))
        }
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note)
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    // AI summary of note
    fun summarizeNote(note: Note) {
        viewModelScope.launch {
            val prompt = """
                Provide a short, structured bullet-point summary of the following note content. Keep it extremely precise and practical, perfect for action items.
                
                Note Title: ${note.title}
                Content:
                ${note.content}
            """.trimIndent()

            val response = GeminiClient.askGemini(prompt)
            repository.updateNote(note.copy(summary = response))
        }
    }

    // AI goal breakout to tasks
    fun breakGoalIntoTasks(goalTitle: String, category: String = "Work") {
        viewModelScope.launch {
            val prompt = """
                The user wants to accomplish this major goal: "$goalTitle".
                Break this goal down into exactly 3 or 4 clear, action-oriented, independent, bite-sized tasks.
                Output ONLY the task names as a comma-separated list, with no numbering, intro or outro text.
                Format like: Task one, Task two, Task three
            """.trimIndent()

            val response = GeminiClient.askGemini(prompt)
            if (!response.contains("API Connection Error") && !response.contains("Please configure")) {
                val tasksGenerated = response.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                tasksGenerated.forEach { taskTitle ->
                    addTask(taskTitle, category, "High")
                }
                // Prepend an AI conversation message reporting the success
                repository.insertMessage(ChatMessage(
                    sender = "ai",
                    content = "Goal Breakdown Done! I have added these task milestones to your Today planner:\n" + tasksGenerated.joinToString("\n") { "• $it" }
                ))
            } else {
                repository.insertMessage(ChatMessage(sender = "ai", content = response))
            }
        }
    }

    // AI Dashboard planner suggestion
    fun fetchAiPlannerSuggestion() {
        viewModelScope.launch {
            _isSuggestionLoading.value = true
            val pending = tasks.value.filter { !it.isCompleted }
            val completed = tasks.value.filter { it.isCompleted }
            val activeHabits = habits.value

            val prompt = """
                You are a sophisticated personal productivity planner.
                Here are the user's workspace statistics:
                - Active Pending Tasks: ${pending.size} (${pending.joinToString { it.title }})
                - Completed Today Tasks: ${completed.size}
                - Habit Streaks active count: ${activeHabits.size} (Streaks: ${activeHabits.joinToString { "${it.title}: ${it.streak} days" }})
                
                Provide exactly ONE short, inspiring planner suggestion or productivity hack based on their current load. Keep it under 20 words, starting with: "You have..." and recommending a clear focus.
                Example: "You have 3 deep work tasks pending. I recommend dedicating 2 Pomodoros to write the API Schema today."
            """.trimIndent()

            val response = GeminiClient.askGemini(prompt)
            _aiSuggestion.value = response
            _isSuggestionLoading.value = false
        }
    }

    // AI Assistant Chat Messages
    fun sendChatMessage(text: String) {
        if (text.trim().isEmpty()) return
        viewModelScope.launch {
            // User Msg
            repository.insertMessage(ChatMessage(sender = "user", content = text))

            _isChatLoading.value = true

            val pendingTasksStr = tasks.value.filter { !it.isCompleted }.joinToString { "• ${it.title} (${it.category})" }
            val activeHabitsStr = habits.value.joinToString { "• ${it.title} (Streak: ${it.streak})" }
            val recentNotesStr = notes.value.take(3).joinToString { "• ${it.title}" }

            val prompt = """
                You are ZenPlan's minimalist AI Personal Assistant.
                User context:
                - Pending tasks today:
                $pendingTasksStr
                - Habit tracking:
                $activeHabitsStr
                - Recent Notes:
                $recentNotesStr
                
                User says: "$text"
                
                Write a response that is helpful, highly practical, clean, and beautifully structured. Be concise.
            """.trimIndent()

            val aiResponse = GeminiClient.askGemini(prompt)
            repository.insertMessage(ChatMessage(sender = "ai", content = aiResponse))
            _isChatLoading.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    // Pomodoro Timer Controls
    fun toggleTimer() {
        if (_isTimerRunning.value) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    private fun startTimer() {
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_timerSecondsLeft.value > 0) {
                delay(1000)
                _timerSecondsLeft.value -= 1
            }
            // Timer complete! Log focus session!
            repository.insertSession(FocusSession(durationMinutes = _timerDurationMinutes.value))
            _timerSecondsLeft.value = _timerDurationMinutes.value * 60
            _isTimerRunning.value = false
        }
    }

    private fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
    }

    fun resetTimer() {
        pauseTimer()
        _timerSecondsLeft.value = _timerDurationMinutes.value * 60
    }

    fun setTimerDuration(minutes: Int) {
        pauseTimer()
        _timerDurationMinutes.value = minutes
        _timerSecondsLeft.value = minutes * 60
    }

    fun toggleDarkMode() {
        _isDarkModeEnabled.value = !_isDarkModeEnabled.value
    }

    fun toggleNotifications() {
        _isNotificationsEnabled.value = !_isNotificationsEnabled.value
    }

    fun setProfilePicture(avatarId: Int) {
        _profilePictureId.value = avatarId
    }

    fun updateUserProfile(name: String, email: String, pictureId: Int) {
        _userName.value = name
        _userEmail.value = email
        _profilePictureId.value = pictureId
        addGoogleLog("Profile credentials updated.")
    }

    fun loginUser(name: String, email: String) {
        _userName.value = name
        _userEmail.value = email
        _isLoggedIn.value = true
    }

    fun logoutUser() {
        _isLoggedIn.value = false
        _hasCompletedSplash.value = true // Ensure splash isn't reset on logout
    }

    fun toggleGoogleCalendar() {
        viewModelScope.launch {
            _isGoogleLoading.value = true
            delay(1000)
            _isGoogleCalendarSynced.value = !_isGoogleCalendarSynced.value
            _isGoogleLoading.value = false
            if (_isGoogleCalendarSynced.value) {
                addGoogleLog("Successfully authenticated & synced 4 events from Google Calendar.")
            } else {
                addGoogleLog("Disconnected Google Calendar integration.")
            }
        }
    }

    fun toggleGoogleSheets() {
        viewModelScope.launch {
            _isGoogleLoading.value = true
            delay(1000)
            _isGoogleSheetsSynced.value = !_isGoogleSheetsSynced.value
            _isGoogleLoading.value = false
            if (_isGoogleSheetsSynced.value) {
                addGoogleLog("Synced Achievements to Google Sheets 'ZenPlan_Stats.xlsx'.")
            } else {
                addGoogleLog("Stopped live Sheets backup.")
            }
        }
    }

    fun toggleGoogleDocs() {
        viewModelScope.launch {
            _isGoogleLoading.value = true
            delay(1000)
            _isGoogleDocsSynced.value = !_isGoogleDocsSynced.value
            _isGoogleLoading.value = false
            if (_isGoogleDocsSynced.value) {
                addGoogleLog("Connected Google Docs. Live Note exporting enabled.")
            } else {
                addGoogleLog("Disconnected Google Docs note backups.")
            }
        }
    }

    fun addGoogleLog(log: String) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val time = sdf.format(Date())
        val newList = _googleLogList.value.toMutableList()
        newList.add(0, "[$time] $log")
        _googleLogList.value = newList.take(20) // Limit logs size
    }

    fun exportNoteToDocs(noteTitle: String) {
        if (!_isGoogleDocsSynced.value) return
        viewModelScope.launch {
            addGoogleLog("Exported modern note '$noteTitle' directly to Google Docs successfully.")
        }
    }

    fun generateWeeklyReport() {
        viewModelScope.launch {
            _isWeeklyReportLoading.value = true
            val pendingCount = tasks.value.count { !it.isCompleted }
            val completedCount = tasks.value.count { it.isCompleted }
            val habitsList = habits.value
            val sessionsCount = sessions.value.size
            val totalFocusTime = sessions.value.sumOf { it.durationMinutes }

            val prompt = """
                You are a premium performance coach compiling ZenPlan's Weekly AI Report.
                Current Stats:
                - Tasks Finished: $completedCount out of ${pendingCount + completedCount}
                - Habit active list size: ${habitsList.size} (${habitsList.joinToString { "${it.title}: Streak of ${it.streak} days" }})
                - Focus sessions elapsed: $sessionsCount sessions ($totalFocusTime total deep focus minutes)
                
                Please write a comprehensive, extremely motivating, well-structured Weekly AI Report. It must contain:
                1. **Productivity Index Summary**: A rated percentage and 1-line verdict.
                2. **Missed Habits Analytics**: Highlight habits that need attention.
                3. **Top Achievements**: Praise active strengths.
                4. **Actionable Growth & Focus Tips**: 2 strategic recommendations for next week.
                
                Format the answer beautifully with clear headers and bullet points.
            """.trimIndent()

            val response = GeminiClient.askGemini(prompt)
            _weeklyAiReport.value = response
            _isWeeklyReportLoading.value = false
        }
    }

    // Helper Date functions
    private fun getTodayDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun getYesterdayDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DATE, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(cal.time)
    }
}
