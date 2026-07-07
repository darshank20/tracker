package com.darshan.tracker.gamification

/** Pure streak/XP math, kept free of Android dependencies so it is unit-testable. */
object Stats {

    const val XP_PER_COMPLETION = 10
    const val XP_PER_LEVEL = 100

    /**
     * Current streak in days. A streak is a run of consecutive days with at least one
     * completed task. If nothing is done yet *today* the streak ending yesterday still
     * counts (it isn't broken until midnight).
     */
    fun currentStreak(completionDays: Collection<Long>, today: Long): Int {
        val days = completionDays.toHashSet()
        var day = if (today in days) today else today - 1
        var streak = 0
        while (day in days) {
            streak++
            day--
        }
        return streak
    }

    /** Longest run of consecutive completion days ever achieved. */
    fun bestStreak(completionDays: Collection<Long>): Int {
        if (completionDays.isEmpty()) return 0
        val sorted = completionDays.toSortedSet().toList()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1] + 1) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /** True when the streak is alive only because of yesterday — i.e. at risk today. */
    fun streakAtRisk(completionDays: Collection<Long>, today: Long): Boolean {
        val days = completionDays.toHashSet()
        return today !in days && (today - 1) in days
    }

    fun xp(totalCompletions: Int): Int = totalCompletions * XP_PER_COMPLETION

    fun level(xp: Int): Int = xp / XP_PER_LEVEL + 1

    /** Progress towards the next level, in [0, 1). */
    fun levelProgress(xp: Int): Float = (xp % XP_PER_LEVEL) / XP_PER_LEVEL.toFloat()
}
