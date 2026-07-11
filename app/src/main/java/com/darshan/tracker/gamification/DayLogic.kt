package com.darshan.tracker.gamification

/** Pure per-day assignment/completion logic, Android-free so it is unit-testable. */
object DayLogic {

    /** The bits of a task that day logic needs. */
    data class TaskInfo(
        val id: Long,
        val creationDay: Long,
        val isRecurring: Boolean
    )

    enum class DayStatus {
        /** No tasks assigned that day. */
        NONE,

        /** Every assigned task was completed. */
        COMPLETE,

        /** At least one — but not all — assigned tasks completed. */
        PARTIAL,

        /** Tasks were assigned but none completed. */
        MISSED
    }

    /**
     * Whether a task counts as "assigned" on [day]. Recurring tasks are assigned every
     * day from creation. One-time tasks are assigned from creation until the day they
     * were completed (inclusive); if never completed they stay assigned indefinitely.
     */
    fun assignedOn(task: TaskInfo, day: Long, oneTimeDoneDay: Map<Long, Long>): Boolean {
        if (day < task.creationDay) return false
        if (task.isRecurring) return true
        val doneDay = oneTimeDoneDay[task.id] ?: return true
        return day <= doneDay
    }

    fun statusFor(
        tasks: List<TaskInfo>,
        completedIds: Set<Long>,
        day: Long,
        oneTimeDoneDay: Map<Long, Long>
    ): DayStatus {
        val assigned = tasks.filter { assignedOn(it, day, oneTimeDoneDay) }
        if (assigned.isEmpty()) return DayStatus.NONE
        val done = assigned.count { it.id in completedIds }
        return when {
            done == assigned.size -> DayStatus.COMPLETE
            done > 0 -> DayStatus.PARTIAL
            else -> DayStatus.MISSED
        }
    }

    /** Status for every day in [fromDay]..[toDay]. */
    fun statuses(
        tasks: List<TaskInfo>,
        completionsByDay: Map<Long, Set<Long>>,
        oneTimeDoneDay: Map<Long, Long>,
        fromDay: Long,
        toDay: Long
    ): Map<Long, DayStatus> {
        if (tasks.isEmpty() || fromDay > toDay) return emptyMap()
        return (fromDay..toDay).associateWith { day ->
            statusFor(tasks, completionsByDay[day] ?: emptySet(), day, oneTimeDoneDay)
        }
    }
}
