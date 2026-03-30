package org.example.taskmanager.repository

import org.example.taskmanager.exception.OptimisticLockException
import org.example.taskmanager.mapper.TaskRowMapper
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.Timestamp
import java.time.LocalDateTime

@Repository
class TaskRepository(private val jdbcTemplate: JdbcTemplate) {

    private val taskRowMapper = TaskRowMapper()

    fun save(task: Task): Task {
        val now = LocalDateTime.now()
        return if (task.id == null) {
            insertTask(task, now)
        } else {
            updateTask(task, now)
        }
    }

    private fun insertTask(task: Task, now: LocalDateTime): Task {
        jdbcTemplate.update(
            """
            INSERT INTO tasks (title, description, status, version, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            task.title,
            task.description,
            task.status.name,
            0,
            Timestamp.valueOf(now),
            Timestamp.valueOf(now)
        )

        val id = jdbcTemplate.queryForObject("SELECT SCOPE_IDENTITY()", Long::class.java) ?: 0

        return task.copy(
            id = id,
            version = 0,
            createdAt = now,
            updatedAt = now
        )
    }

    private fun updateTask(task: Task, now: LocalDateTime): Task {
        val updatedRows = jdbcTemplate.update(
            """
            UPDATE tasks 
            SET title = ?, 
                description = ?, 
                status = ?,
                version = version + 1,
                updated_at = ?
            WHERE id = ? AND version = ?
            """,
            task.title,
            task.description,
            task.status.name,
            Timestamp.valueOf(now),
            task.id,
            task.version
        )

        if (updatedRows == 0) {
            throw OptimisticLockException("Task with id ${task.id} was updated by another transaction")
        }

        return task.copy(
            version = task.version + 1,
            updatedAt = now
        )
    }

    fun findById(id: Long): Task? {
        val tasks = jdbcTemplate.query(
            """
            SELECT id, title, description, status, version, created_at, updated_at 
            FROM tasks 
            WHERE id = ?
            """,
            taskRowMapper,
            id
        )
        return tasks.singleOrNull()
    }

    fun findAllWithPagination(page: Int, size: Int, status: TaskStatus?): List<Task> {
        val offset = page * size
        val sql = StringBuilder("""
            SELECT id, title, description, status, version, created_at, updated_at 
            FROM tasks
        """)

        val params = mutableListOf<Any>()

        if (status != null) {
            sql.append(" WHERE status = ?")
            params.add(status.name)
        }

        sql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?")
        params.add(size)
        params.add(offset)

        return jdbcTemplate.query(sql.toString(), taskRowMapper, *params.toTypedArray())
    }

    fun countByStatus(status: TaskStatus?): Long {
        return if (status != null) {
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tasks WHERE status = ?",
                Long::class.java,
                status.name
            ) ?: 0
        } else {
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tasks", Long::class.java) ?: 0
        }
    }

    fun updateStatus(id: Long, status: TaskStatus, expectedVersion: Long): Boolean {
        val now = LocalDateTime.now()
        val updatedRows = jdbcTemplate.update(
            """
            UPDATE tasks 
            SET status = ?, 
                version = version + 1,
                updated_at = ?
            WHERE id = ? AND version = ?
            """,
            status.name,
            Timestamp.valueOf(now),
            id,
            expectedVersion
        )

        return updatedRows > 0
    }

    fun deleteById(id: Long, expectedVersion: Long): Boolean {
        val updatedRows = jdbcTemplate.update(
            "DELETE FROM tasks WHERE id = ? AND version = ?",
            id,
            expectedVersion
        )

        return updatedRows > 0
    }
}