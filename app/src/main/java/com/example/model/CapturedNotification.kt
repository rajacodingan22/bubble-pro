package com.example.model

data class CapturedNotification(
    val packageName: String,
    val title: String,
    val text: String,
    val timeMillis: Long,
)
