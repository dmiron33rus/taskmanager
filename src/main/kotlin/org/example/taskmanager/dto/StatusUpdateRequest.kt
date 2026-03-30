package org.example.taskmanager.dto

import jakarta.validation.constraints.NotNull
import org.example.taskmanager.model.TaskStatus

data class StatusUpdateRequest (
    @field:NotNull(message = "Status is required")
    val status: TaskStatus
)