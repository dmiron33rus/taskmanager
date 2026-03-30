package org.example.taskmanager.controller

import org.example.taskmanager.dto.PageResponse
import org.example.taskmanager.dto.StatusUpdateRequest
import org.example.taskmanager.dto.TaskRequest
import org.example.taskmanager.dto.TaskResponse
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.service.TaskService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import reactor.core.publisher.Mono

@RestController
@RequestMapping("/api/tasks")
class TaskController(private val taskService: TaskService) {

    @PostMapping
    fun createTask(@Valid @RequestBody request: TaskRequest): Mono<ResponseEntity<TaskResponse>> {
        return taskService.createTask(request)
            .map { ResponseEntity.status(HttpStatus.CREATED).body(it) }
    }

    @GetMapping("/{id}")
    fun getTaskById(@PathVariable id: Long): Mono<ResponseEntity<TaskResponse>> {
        return taskService.getTaskById(id)
            .map { ResponseEntity.ok(it) }
    }

    @GetMapping
    fun getTasks(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
        @RequestParam(required = false) status: TaskStatus?
    ): Mono<ResponseEntity<PageResponse<TaskResponse>>> {
        val validSize = if (size > 100) 100 else if (size < 1) 10 else size
        val validPage = if (page < 0) 0 else page

        return taskService.getTasks(validPage, validSize, status)
            .map { ResponseEntity.ok(it) }
    }

    @PatchMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @Valid @RequestBody request: StatusUpdateRequest
    ): Mono<ResponseEntity<TaskResponse>> {
        return taskService.updateStatus(id, request)
            .map { ResponseEntity.ok(it) }
    }

    @DeleteMapping("/{id}")
    fun deleteTask(@PathVariable id: Long): Mono<ResponseEntity<Void>> {
        return taskService.deleteTask(id)
            .then(Mono.just(ResponseEntity.noContent().build()))
    }
}