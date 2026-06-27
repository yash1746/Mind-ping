package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val taskDao = AppDatabase.getDatabase(application).taskDao()
    private val repository = TaskRepository(taskDao)

    // Flow of all tasks from Room
    val allTasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI state states
    var isDarkTheme by mutableStateOf(true) // Start as dark theme (Kinetic Noir) by default to give a high-performance first impression!
    var activeTab by mutableStateOf(0) // 0: Speak, 1: Map/Explore, 2: Tasks, 3: Profile
    var micStatus by mutableStateOf("idle") // "idle", "listening", "processing"
    var speakText by mutableStateOf("")
    var routeSimulationActive by mutableStateOf(false) // Triggered by clicking "Simulate Route Home"
    var efficiencyTip by mutableStateOf("Return books is right next to your route to Whole Foods. Save 12 mins by doing both now.")

    init {
        // Seed default database tasks if they don't exist yet
        viewModelScope.launch {
            allTasks.collect { tasks ->
                if (tasks.isEmpty()) {
                    seedDefaultTasks()
                } else {
                    updateEfficiencyTip(tasks)
                }
            }
        }
    }

    private suspend fun seedDefaultTasks() {
        val defaultTasks = listOf(
            Task(title = "Drop off tax forms", locationName = "Registry Office", category = "Errands", isPendingStop = true),
            Task(title = "Pick up coffee", locationName = "Starbucks", category = "Groceries", isPendingStop = true),
            Task(title = "System architecture review", locationName = "Tech Hub • Zoom", category = "Work", isPendingStop = true),
            Task(title = "Order kinetic sensors", locationName = "Supply Portal", category = "Work", isPendingStop = true),
            Task(title = "Workout: High-Intensity Noir", locationName = "Vanguard Gym", category = "Errands", isPendingStop = true),
            Task(title = "Buy milk", locationName = "Whole Foods Market", category = "Groceries", isPendingStop = true, distance = 0.4),
            Task(title = "Return books", locationName = "Public Library", category = "Errands", dueDate = "Overdue", isPendingStop = true, distance = 1.2),
            Task(title = "Q3 Strategy Review", locationName = "Office", category = "High Priority", dueDate = "Due today, 4:00 PM", isHighPriority = true),
            Task(title = "Client Presentation Draft", locationName = "Critical impact", category = "High Priority", isHighPriority = true),
            Task(title = "Update team onboarding docs", locationName = "Internal wiki", category = "Work"),
            Task(title = "Review PR for dashboard rewrite", locationName = "GitHub repository", category = "Work"),
            Task(title = "Collect parcel from reception", locationName = "Before 6 PM", category = "Errands")
        )
        for (task in defaultTasks) {
            repository.insert(task)
        }
    }

    fun addTask(title: String, category: String, location: String, isHighPriority: Boolean, isPendingStop: Boolean) {
        viewModelScope.launch {
            repository.insert(
                Task(
                    title = title,
                    locationName = location,
                    category = category,
                    isHighPriority = isHighPriority,
                    isPendingStop = isPendingStop
                )
            )
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.update(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.delete(task)
        }
    }

    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
    }

    fun simulateRouteHome() {
        routeSimulationActive = true
    }

    fun dismissSimulation() {
        routeSimulationActive = false
    }

    fun addPendingStop(taskTitle: String, locationName: String) {
        viewModelScope.launch {
            // Find task and set it as completed, or insert a new one, or set routeSimulationActive to false
            routeSimulationActive = false
            repository.insert(
                Task(
                    title = taskTitle,
                    locationName = locationName,
                    category = "Errands",
                    isPendingStop = true
                )
            )
        }
    }

    fun startListening() {
        micStatus = "listening"
        speakText = ""
    }

    fun stopAndProcessListening(text: String) {
        micStatus = "processing"
        speakText = text
        viewModelScope.launch {
            // Call Gemini
            val parsed = GeminiClient.parseVoiceInput(text)
            repository.insert(
                Task(
                    title = parsed.title,
                    locationName = parsed.locationName,
                    category = parsed.category,
                    isHighPriority = parsed.isHighPriority,
                    isPendingStop = parsed.isPendingStop
                )
            )
            micStatus = "idle"
            speakText = ""
            // Auto switch to Tasks tab to see the newly added task!
            activeTab = 2
        }
    }

    fun triggerQuickVoiceInput(text: String) {
        micStatus = "processing"
        viewModelScope.launch {
            val parsed = GeminiClient.parseVoiceInput(text)
            repository.insert(
                Task(
                    title = parsed.title,
                    locationName = parsed.locationName,
                    category = parsed.category,
                    isHighPriority = parsed.isHighPriority,
                    isPendingStop = parsed.isPendingStop
                )
            )
            micStatus = "idle"
            activeTab = 2
        }
    }

    fun optimizeRoute() {
        viewModelScope.launch {
            val pendingTaskStops = allTasks.value.filter { !it.isCompleted && it.locationName.isNotEmpty() }
            if (pendingTaskStops.isNotEmpty()) {
                val details = pendingTaskStops.map { "${it.title} at ${it.locationName}" }
                val response = GeminiClient.getEfficiencyTip(details)
                efficiencyTip = response
            } else {
                efficiencyTip = "No location-based tasks to optimize currently."
            }
        }
    }

    private fun updateEfficiencyTip(tasks: List<Task>) {
        val pending = tasks.filter { !it.isCompleted && it.locationName.isNotEmpty() }
        if (pending.size >= 2) {
            val returnBooks = pending.any { it.title.lowercase().contains("book") }
            val buyMilk = pending.any { it.title.lowercase().contains("milk") }
            if (returnBooks && buyMilk) {
                efficiencyTip = "\"Return books\" is right next to your route to \"Whole Foods Market\". Save 12 mins by doing both now."
            }
        }
    }
}
