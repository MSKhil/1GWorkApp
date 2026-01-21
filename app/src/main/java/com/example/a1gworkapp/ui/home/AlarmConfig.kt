package com.example.a1gworkapp.ui.home

import kotlinx.serialization.Serializable

@Serializable
data class AlarmConfig(
    val phoneNumber: String,
    val armCommand: String,
    val disarmCommand: String
)