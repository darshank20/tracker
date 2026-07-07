package com.darshan.tracker

import com.darshan.tracker.gamification.BadgeStats
import com.darshan.tracker.gamification.Badges
import com.darshan.tracker.gamification.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {

    private val today = 20_000L

    @Test
    fun `empty history has no streak`() {
        assertEquals(0, Stats.currentStreak(emptyList(), today))
        assertEquals(0, Stats.bestStreak(emptyList()))
        assertFalse(Stats.streakAtRisk(emptyList(), today))
    }

    @Test
    fun `streak counts consecutive days ending today`() {
        val days = listOf(today, today - 1, today - 2)
        assertEquals(3, Stats.currentStreak(days, today))
        assertFalse(Stats.streakAtRisk(days, today))
    }

    @Test
    fun `streak ending yesterday still counts but is at risk`() {
        val days = listOf(today - 1, today - 2)
        assertEquals(2, Stats.currentStreak(days, today))
        assertTrue(Stats.streakAtRisk(days, today))
    }

    @Test
    fun `gap breaks the streak`() {
        val days = listOf(today, today - 2, today - 3)
        assertEquals(1, Stats.currentStreak(days, today))
    }

    @Test
    fun `best streak finds longest historical run`() {
        val days = listOf(100L, 101L, 102L, 103L, 200L, 201L)
        assertEquals(4, Stats.bestStreak(days))
    }

    @Test
    fun `xp and levels`() {
        assertEquals(0, Stats.xp(0))
        assertEquals(1, Stats.level(0))
        assertEquals(50, Stats.xp(5))
        assertEquals(1, Stats.level(50))
        assertEquals(2, Stats.level(100))
        assertEquals(0.5f, Stats.levelProgress(50), 0.001f)
    }

    @Test
    fun `badges award once and only when earned`() {
        val base = BadgeStats(
            totalCompletions = 0, currentStreak = 0, bestStreak = 0,
            healthCompletions = 0, workCompletions = 0, level = 1,
            shareCount = 0, perfectDayToday = false
        )
        assertTrue(Badges.newlyEarned(base, emptySet()).isEmpty())

        val oneDone = base.copy(totalCompletions = 1)
        val earned = Badges.newlyEarned(oneDone, emptySet())
        assertEquals(listOf("first_step"), earned.map { it.id })
        assertTrue(Badges.newlyEarned(oneDone, setOf("first_step")).isEmpty())
    }

    @Test
    fun `streak badges use best of current and historical streak`() {
        val stats = BadgeStats(
            totalCompletions = 20, currentStreak = 0, bestStreak = 7,
            healthCompletions = 10, workCompletions = 10, level = 3,
            shareCount = 0, perfectDayToday = false
        )
        val ids = Badges.newlyEarned(stats, emptySet()).map { it.id }
        assertTrue("streak_7" in ids)
        assertTrue("streak_3" in ids)
        assertFalse("streak_14" in ids)
    }
}
