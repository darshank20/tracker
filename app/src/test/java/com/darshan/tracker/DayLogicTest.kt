package com.darshan.tracker

import com.darshan.tracker.gamification.DayLogic
import com.darshan.tracker.gamification.DayLogic.DayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayLogicTest {

    private val day = 20_000L
    private fun recurring(id: Long, created: Long = day - 10) =
        DayLogic.TaskInfo(id, created, isRecurring = true)

    private fun oneTime(id: Long, created: Long = day - 10) =
        DayLogic.TaskInfo(id, created, isRecurring = false)

    @Test
    fun `no tasks means NONE`() {
        assertEquals(
            emptyMap<Long, DayStatus>(),
            DayLogic.statuses(emptyList(), emptyMap(), emptyMap(), day, day)
        )
        assertEquals(DayStatus.NONE, DayLogic.statusFor(emptyList(), emptySet(), day, emptyMap()))
    }

    @Test
    fun `tasks are not assigned before their creation day`() {
        val task = recurring(1, created = day)
        assertFalse(DayLogic.assignedOn(task, day - 1, emptyMap()))
        assertTrue(DayLogic.assignedOn(task, day, emptyMap()))
        assertEquals(DayStatus.NONE, DayLogic.statusFor(listOf(task), emptySet(), day - 1, emptyMap()))
    }

    @Test
    fun `all completed is COMPLETE`() {
        val tasks = listOf(recurring(1), recurring(2))
        assertEquals(
            DayStatus.COMPLETE,
            DayLogic.statusFor(tasks, setOf(1L, 2L), day, emptyMap())
        )
    }

    @Test
    fun `at least one but not all completed is PARTIAL`() {
        val tasks = listOf(recurring(1), recurring(2), recurring(3))
        assertEquals(
            DayStatus.PARTIAL,
            DayLogic.statusFor(tasks, setOf(2L), day, emptyMap())
        )
    }

    @Test
    fun `none completed is MISSED`() {
        val tasks = listOf(recurring(1))
        assertEquals(DayStatus.MISSED, DayLogic.statusFor(tasks, emptySet(), day, emptyMap()))
    }

    @Test
    fun `one-time task stops being assigned after its completion day`() {
        val task = oneTime(5)
        val doneDay = mapOf(5L to day)
        assertTrue(DayLogic.assignedOn(task, day - 1, doneDay))
        assertTrue(DayLogic.assignedOn(task, day, doneDay))
        assertFalse(DayLogic.assignedOn(task, day + 1, doneDay))
        // Never-completed one-time task stays assigned
        assertTrue(DayLogic.assignedOn(task, day + 30, emptyMap()))
    }

    @Test
    fun `statuses covers the whole range`() {
        val tasks = listOf(recurring(1, created = day - 2))
        val byDay = mapOf(day - 2 to setOf(1L), day - 1 to emptySet<Long>())
        val result = DayLogic.statuses(tasks, byDay, emptyMap(), day - 2, day)
        assertEquals(DayStatus.COMPLETE, result[day - 2])
        assertEquals(DayStatus.MISSED, result[day - 1])
        assertEquals(DayStatus.MISSED, result[day])
        assertEquals(3, result.size)
    }
}
