package com.darshan.tracker.gamification

/** Everything a badge condition can look at. */
data class BadgeStats(
    val totalCompletions: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val healthCompletions: Int,
    val workCompletions: Int,
    val level: Int,
    val shareCount: Int,
    /** True if every task on today's checklist is complete (and there was at least one task). */
    val perfectDayToday: Boolean
)

data class Badge(
    val id: String,
    val name: String,
    val emoji: String,
    val description: String,
    val condition: (BadgeStats) -> Boolean
)

object Badges {

    val ALL: List<Badge> = listOf(
        Badge("first_step", "First Step", "🌱", "Complete your first task") {
            it.totalCompletions >= 1
        },
        Badge("ten_tasks", "Getting Going", "✨", "Complete 10 tasks") {
            it.totalCompletions >= 10
        },
        Badge("fifty_tasks", "Bronze Medal", "🥉", "Complete 50 tasks") {
            it.totalCompletions >= 50
        },
        Badge("hundred_tasks", "Silver Medal", "🥈", "Complete 100 tasks") {
            it.totalCompletions >= 100
        },
        Badge("fivehundred_tasks", "Gold Medal", "🥇", "Complete 500 tasks") {
            it.totalCompletions >= 500
        },
        Badge("streak_3", "Warming Up", "🔥", "Keep a 3-day streak") {
            maxOf(it.currentStreak, it.bestStreak) >= 3
        },
        Badge("streak_7", "One Week Strong", "🏅", "Keep a 7-day streak") {
            maxOf(it.currentStreak, it.bestStreak) >= 7
        },
        Badge("streak_14", "Fortnight Fighter", "🎖️", "Keep a 14-day streak") {
            maxOf(it.currentStreak, it.bestStreak) >= 14
        },
        Badge("streak_30", "Monthly Master", "🏆", "Keep a 30-day streak") {
            maxOf(it.currentStreak, it.bestStreak) >= 30
        },
        Badge("streak_100", "Centurion", "👑", "Keep a 100-day streak") {
            maxOf(it.currentStreak, it.bestStreak) >= 100
        },
        Badge("perfect_day", "Perfect Day", "✅", "Complete every task on your checklist in one day") {
            it.perfectDayToday
        },
        Badge("health_50", "Health Hero", "💪", "Complete 50 health tasks") {
            it.healthCompletions >= 50
        },
        Badge("work_50", "Work Wizard", "💼", "Complete 50 work tasks") {
            it.workCompletions >= 50
        },
        Badge("level_5", "Rising Star", "⭐", "Reach level 5") {
            it.level >= 5
        },
        Badge("level_10", "Superstar", "🌟", "Reach level 10") {
            it.level >= 10
        },
        Badge("sharer", "Team Player", "🤝", "Share a checklist with a friend") {
            it.shareCount >= 1
        }
    )

    private val byId = ALL.associateBy { it.id }

    fun byId(id: String): Badge? = byId[id]

    /** Badges whose condition now holds but that haven't been awarded yet. */
    fun newlyEarned(stats: BadgeStats, alreadyAwarded: Set<String>): List<Badge> =
        ALL.filter { it.id !in alreadyAwarded && it.condition(stats) }
}
