package org.example.taskmanager.service

import org.example.taskmanager.dto.*
import org.example.taskmanager.exception.OptimisticLockException
import org.example.taskmanager.exception.TaskNotFoundException
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.repository.TaskRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime

@Service
@Transactional
class TaskService(private val taskRepository: TaskRepository) {

    @Transactional
    fun createTask(request: TaskRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            val task = Task(
                id = null,
                title = request.title,
                description = request.description,
                status = TaskStatus.NEW,
                version = 0,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
            val savedTask = taskRepository.save(task)
            mapToResponse(savedTask)
        }.subscribeOn(Schedulers.boundedElastic())
    }

    @Transactional(readOnly = true)
    fun getTaskById(id: Long): Mono<TaskResponse> {
        return Mono.fromCallable { taskRepository.findById(id) }
            .subscribeOn(Schedulers.boundedElastic())
            .flatMap { task ->
                if (task != null) {
                    Mono.just(mapToResponse(task))
                } else {
                    Mono.error(TaskNotFoundException("Task with id $id not found"))
                }
            }
    }

    @Transactional(readOnly = true)
    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> {
        return Mono.fromCallable {
            val tasks = taskRepository.findAllWithPagination(page, size, status)
            val totalElements = taskRepository.countByStatus(status)
            val totalPages = if (size > 0) ((totalElements + size - 1) / size).toInt() else 0

            PageResponse(
                content = tasks.map { mapToResponse(it) },
                page = page,
                size = size,
                totalElements = totalElements,
                totalPages = totalPages
            )
        }.subscribeOn(Schedulers.boundedElastic())
    }

    @Transactional
    fun updateStatus(id: Long, request: StatusUpdateRequest): Mono<TaskResponse> {
        return Mono.fromCallable {
            val existingTask = taskRepository.findById(id)
                ?: throw TaskNotFoundException("Task with id $id not found")

            val updated = taskRepository.updateStatus(id, request.status, existingTask.version)

            if (!updated) {
                throw OptimisticLockException("Task with id $id was updated by another transaction")
            }

            val updatedTask = taskRepository.findById(id)
                ?: throw TaskNotFoundException("Task with id $id not found")

            mapToResponse(updatedTask)
        }.subscribeOn(Schedulers.boundedElastic())
    }

    @Transactional
    fun deleteTask(id: Long): Mono<Void> {
        return Mono.fromCallable {
            val existingTask = taskRepository.findById(id)
                ?: throw TaskNotFoundException("Task with id $id not found")

            val deleted = taskRepository.deleteById(id, existingTask.version)

            if (!deleted) {
                throw OptimisticLockException("Task with id $id was updated by another transaction")
            }
        }.subscribeOn(Schedulers.boundedElastic()).then()
    }

    private fun mapToResponse(task: Task): TaskResponse {
        return TaskResponse(
            id = task.id!!,
            title = task.title,
            description = task.description,
            status = task.status,
            version = task.version,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt
        )
    }
}