package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val locationName: String = "",
    val category: String = "Personal", // e.g. "Work", "Errands", "Personal", "Groceries", "High Priority"
    val dueDate: String = "",
    val distance: Double = 0.0,
    val isCompleted: Boolean = false,
    val isHighPriority: Boolean = false,
    val isPendingStop: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null
)
