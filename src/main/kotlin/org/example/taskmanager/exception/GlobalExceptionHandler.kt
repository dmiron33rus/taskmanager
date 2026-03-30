package org.example.taskmanager.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException::class)
    fun handleTaskNotFound(ex: TaskNotFoundException, exchange: ServerWebExchange): Mono<ResponseEntity<Map<String, Any>>> {
        val path = exchange.request.uri.path
        val message = ex.message ?: "Task not found"

        val body: Map<String, Any> = mapOf(
            "timestamp" to LocalDateTime.now(),
            "status" to HttpStatus.NOT_FOUND.value(),
            "error" to "Not Found",
            "message" to message,
            "path" to path
        )

        return Mono.just(ResponseEntity.status(HttpStatus.NOT_FOUND).body(body))
    }

    @ExceptionHandler(OptimisticLockException::class)
    fun handleOptimisticLock(ex: OptimisticLockException, exchange: ServerWebExchange): Mono<ResponseEntity<Map<String, Any>>> {
        val path = exchange.request.uri.path
        val message = ex.message ?: "Optimistic lock exception"

        val body: Map<String, Any> = mapOf(
            "timestamp" to LocalDateTime.now(),
            "status" to HttpStatus.CONFLICT.value(),
            "error" to "Conflict",
            "message" to message,
            "path" to path
        )

        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT).body(body))
    }

    @ExceptionHandler(WebExchangeBindException::class)
    fun handleValidationExceptions(ex: WebExchangeBindException, exchange: ServerWebExchange): Mono<ResponseEntity<Map<String, Any>>> {
        val path = exchange.request.uri.path

        val errors: Map<String, String> = ex.bindingResult.fieldErrors
            .associate { error ->
                error.field to (error.defaultMessage ?: "Validation error")
            }

        val body: Map<String, Any> = mapOf(
            "timestamp" to LocalDateTime.now(),
            "status" to HttpStatus.BAD_REQUEST.value(),
            "error" to "Validation Failed",
            "errors" to errors,
            "path" to path
        )

        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body))
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(ex: Exception, exchange: ServerWebExchange): Mono<ResponseEntity<Map<String, Any>>> {
        val path = exchange.request.uri.path
        val message = ex.message ?: "Unexpected error occurred"

        val body: Map<String, Any> = mapOf(
            "timestamp" to LocalDateTime.now(),
            "status" to HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "error" to "Internal Server Error",
            "message" to message,
            "path" to path
        )

        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body))
    }
}