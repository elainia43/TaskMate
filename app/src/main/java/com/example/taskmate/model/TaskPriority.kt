package com.example.taskmate.model

enum class TaskPriority(val value: Int, val label: String) {
    LOW(0, "低"),
    MEDIUM(1, "中"),
    HIGH(2, "高");

    companion object {
        fun fromValue(value: Int): TaskPriority {
            return entries.firstOrNull { it.value == value } ?: MEDIUM
        }
    }
}
