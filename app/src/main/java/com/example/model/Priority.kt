package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityHighContainer
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityLowContainer
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.PriorityMediumContainer
import com.example.ui.theme.PriorityNone
import com.example.ui.theme.PriorityNoneContainer

enum class Priority(
    val title: String,
    val color: Color,
    val containerColor: Color,
    val sortWeight: Int
) {
    HIGH("High", PriorityHigh, PriorityHighContainer, 3),
    MEDIUM("Medium", PriorityMedium, PriorityMediumContainer, 2),
    LOW("Low", PriorityLow, PriorityLowContainer, 1),
    NONE("None", PriorityNone, PriorityNoneContainer, 0);

    companion object {
        fun fromString(value: String?): Priority {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
        }
    }
}
