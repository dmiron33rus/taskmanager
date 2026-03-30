package org.example.taskmanager.service

import org.example.taskmanager.dto.StatusUpdateRequest
import org.example.taskmanager.dto.TaskRequest
import org.example.taskmanager.exception.OptimisticLockException
import org.example.taskmanager.exception.TaskNotFoundException
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.repository.TaskRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension
import reactor.test.StepVerifier
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
class TaskServiceTest {

    @Mock
    private lateinit var taskRepository: TaskRepository

    @InjectMocks
    private lateinit var taskService: TaskService

    @Test
    fun `createTask should return created task`() {
        val request = TaskRequest("Test Task", "Description")
        val savedTask = Task(
            id = 1L,
            title = "Test Task",
            description = "Description",
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.save(any(Task::class.java))).thenReturn(savedTask)

        StepVerifier.create(taskService.createTask(request))
            .assertNext { response ->
                assert(response.id == 1L)
                assert(response.title == "Test Task")
                assert(response.status == TaskStatus.NEW)
                assert(response.version == 0L)
            }
            .verifyComplete()

        verify(taskRepository, times(1)).save(any(Task::class.java))
    }

    @Test
    fun `getTaskById should return task when exists`() {
        val task = Task(
            id = 1L,
            title = "Test",
            description = null,
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.findById(1L)).thenReturn(task)

        StepVerifier.create(taskService.getTaskById(1L))
            .assertNext { response ->
                assert(response.id == 1L)
                assert(response.title == "Test")
                assert(response.version == 0L)
            }
            .verifyComplete()
    }

    @Test
    fun `getTaskById should throw exception when task not found`() {
        `when`(taskRepository.findById(1L)).thenReturn(null)

        StepVerifier.create(taskService.getTaskById(1L))
            .expectError(TaskNotFoundException::class.java)
            .verify()
    }

    @Test
    fun `updateStatus should update status with optimistic lock`() {
        val existingTask = Task(
            id = 1L,
            title = "Test",
            description = null,
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        val updatedTask = existingTask.copy(
            status = TaskStatus.DONE,
            version = 1,
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.findById(1L))
            .thenReturn(existingTask)
            .thenReturn(updatedTask)
        `when`(taskRepository.updateStatus(1L, TaskStatus.DONE, 0)).thenReturn(true)

        StepVerifier.create(taskService.updateStatus(1L, StatusUpdateRequest(TaskStatus.DONE)))
            .assertNext { response ->
                assert(response.status == TaskStatus.DONE)
                assert(response.version == 1L)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus should throw OptimisticLockException when version mismatch`() {
        val existingTask = Task(
            id = 1L,
            title = "Test",
            description = null,
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.findById(1L)).thenReturn(existingTask)
        `when`(taskRepository.updateStatus(1L, TaskStatus.DONE, 0)).thenReturn(false)

        StepVerifier.create(taskService.updateStatus(1L, StatusUpdateRequest(TaskStatus.DONE)))
            .expectError(OptimisticLockException::class.java)
            .verify()
    }

    @Test
    fun `deleteTask should delete with optimistic lock`() {
        val existingTask = Task(
            id = 1L,
            title = "Test",
            description = null,
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.findById(1L)).thenReturn(existingTask)
        `when`(taskRepository.deleteById(1L, 0)).thenReturn(true)

        StepVerifier.create(taskService.deleteTask(1L))
            .verifyComplete()
    }

    @Test
    fun `deleteTask should throw OptimisticLockException when version mismatch`() {
        val existingTask = Task(
            id = 1L,
            title = "Test",
            description = null,
            status = TaskStatus.NEW,
            version = 0,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        `when`(taskRepository.findById(1L)).thenReturn(existingTask)
        `when`(taskRepository.deleteById(1L, 0)).thenReturn(false)

        StepVerifier.create(taskService.deleteTask(1L))
            .expectError(OptimisticLockException::class.java)
            .verify()
    }

    @Test
    fun `getTasks should return paginated tasks with correct version`() {
        val tasks = listOf(
            Task(
                id = 1L,
                title = "Task1",
                description = null,
                status = TaskStatus.NEW,
                version = 0,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        )

        `when`(taskRepository.findAllWithPagination(0, 10, TaskStatus.NEW)).thenReturn(tasks)
        `when`(taskRepository.countByStatus(TaskStatus.NEW)).thenReturn(1L)

        StepVerifier.create(taskService.getTasks(0, 10, TaskStatus.NEW))
            .assertNext { page ->
                assert(page.content.size == 1)
                assert(page.page == 0)
                assert(page.size == 10)
                assert(page.totalElements == 1L)
                assert(page.totalPages == 1)
                assert(page.content.first().version == 0L)
            }
            .verifyComplete()
    }
}