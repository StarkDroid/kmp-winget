package com.velocity.kmpwinget.domain.model

import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi

enum class TaskStatus {
    QUEUED,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

data class UpdateTask(
    val id: Long = nextTaskId(),
    val pkg: Package,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progress: Float = 0f,
    val message: String = "Queued",
    val logs: String = "",
    val errorMessage: String? = null
) {
    companion object {
        @OptIn(ExperimentalAtomicApi::class)
        private val idCounter = AtomicLong(0L)

        @OptIn(ExperimentalAtomicApi::class)
        fun nextTaskId(): Long {
            while (true) {
                val current = idCounter.load()
                val next = current + 1L
                if (idCounter.compareAndSet(current, next)) return next
            }
        }
    }
}

data class BackgroundQueueState(
    val tasks: List<UpdateTask> = emptyList(),
    val isRunning: Boolean = false,
    val isExpanded: Boolean = false
) {
    val totalCount: Int get() = tasks.size
    val completedCount: Int get() = tasks.count { it.status == TaskStatus.COMPLETED }
    val failedCount: Int get() = tasks.count { it.status == TaskStatus.FAILED }
    val inProgressTask: UpdateTask? get() = tasks.firstOrNull { it.status == TaskStatus.IN_PROGRESS }
    val overallProgress: Float
        get() = if (tasks.isEmpty()) 0f else (completedCount.toFloat() / tasks.size.toFloat())
}
