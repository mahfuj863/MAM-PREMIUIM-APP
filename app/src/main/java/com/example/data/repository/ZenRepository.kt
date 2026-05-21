package com.example.data.repository

import com.example.data.models.*
import com.example.data.db.*
import kotlinx.coroutines.flow.Flow

class ZenRepository(
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val noteDao: NoteDao,
    private val focusSessionDao: FocusSessionDao,
    private val chatMessageDao: ChatMessageDao
) {
    // Tasks
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    fun getTasksByDate(date: String): Flow<List<Task>> = taskDao.getTasksByDate(date)
    suspend fun insertTask(task: Task) = taskDao.insertTask(task)
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)

    // Habits
    val allHabits: Flow<List<Habit>> = habitDao.getAllHabits()
    suspend fun insertHabit(habit: Habit) = habitDao.insertHabit(habit)
    suspend fun updateHabit(habit: Habit) = habitDao.updateHabit(habit)
    suspend fun deleteHabit(habit: Habit) = habitDao.deleteHabit(habit)

    // Notes
    val allNotes: Flow<List<Note>> = noteDao.getAllNotes()
    suspend fun insertNote(note: Note) = noteDao.insertNote(note)
    suspend fun updateNote(note: Note) = noteDao.updateNote(note)
    suspend fun deleteNote(note: Note) = noteDao.deleteNote(note)

    // Focus Sessions
    val allSessions: Flow<List<FocusSession>> = focusSessionDao.getAllSessions()
    suspend fun insertSession(session: FocusSession) = focusSessionDao.insertSession(session)

    // Chat History
    val allMessages: Flow<List<ChatMessage>> = chatMessageDao.getAllMessages()
    suspend fun insertMessage(message: ChatMessage) = chatMessageDao.insertMessage(message)
    suspend fun clearChatHistory() = chatMessageDao.clearHistory()
}
