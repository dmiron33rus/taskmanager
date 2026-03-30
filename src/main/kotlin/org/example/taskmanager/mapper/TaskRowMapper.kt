package org.example.taskmanager.mapper

import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.springframework.jdbc.core.RowMapper
import java.sql.ResultSet

class TaskRowMapper : RowMapper<Task> {
    override fun mapRow(rs: ResultSet, rowNum: Int): Task {
        return Task(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TaskStatus.valueOf(rs.getString("status")),
            version = rs.getLong("version"),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
            updatedAt = rs.getTimestamp("updated_at").toLocalDateTime()
        )
    }
}