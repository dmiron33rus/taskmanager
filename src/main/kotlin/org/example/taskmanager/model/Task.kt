package org.example.taskmanager.model

import java.time.LocalDateTime

data class Task (
    val id: Long?,
    val title: String,
    val description: String?,
    val status: TaskStatus,
    val version: Long,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
    )