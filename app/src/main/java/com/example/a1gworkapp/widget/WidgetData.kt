package com.example.a1gworkapp.widget

import kotlinx.serialization.Serializable

@Serializable
data class WidgetDayModel (
    val dayName: String,
    val date: String,
    val workTime: String,
    val isToday: Boolean = false
)