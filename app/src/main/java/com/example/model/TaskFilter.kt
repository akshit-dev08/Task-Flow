package com.example.model

enum class TaskFilter(val title: String) {
    ALL("All Tasks"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    HIGH_PRIORITY("High Priority"),
    OVERDUE("Overdue"),
    COMPLETED("Completed")
}

enum class TaskSort(val title: String) {
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
    CREATED_DATE("Newest First"),
    TITLE("Alphabetical")
}
