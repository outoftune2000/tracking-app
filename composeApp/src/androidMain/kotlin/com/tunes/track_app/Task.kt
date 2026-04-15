package com.tunes.track_app

enum class TaskCategory(val label: String) {
    WORK("Work"),
    PERSONAL("Personal"),
    SHOPPING("Shopping"),
    HEALTH("Health"),
    OTHER("Other");

    companion object {
        fun fromOrdinal(ordinal: Int): TaskCategory {
            return entries.getOrElse(ordinal) { OTHER }
        }
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromOrdinal(ordinal: Int): TaskPriority {
            return entries.getOrElse(ordinal) { MEDIUM }
        }
    }
}

data class Task(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val dueDate: Long? = null
)