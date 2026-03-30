package org.example.taskmanager.dto

import org.example.taskmanager.model.TaskStatus
import java.time.LocalDateTime

data class TaskResponse (
    val id: Long,
    val title: String,
    val description: String?,
    val status: TaskStatus,
    val version: Long,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)
