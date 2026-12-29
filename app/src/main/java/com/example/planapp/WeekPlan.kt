package com.example.planapp

object Workouts {
    const val ROWS = "Chest Supported Rows"
    const val BENCH_PRESS = "Bench Press"
    const val PULLUPS = "Pullups"
    const val LANDMINE_PRESS = "Landmine Press"
}

enum class Weekday(val title: String, val initialWorkout: String) {
    SUNDAY("Sunday", Workouts.ROWS),
    MONDAY("Monday", Workouts.BENCH_PRESS),
    TUESDAY("Tuesday", Workouts.PULLUPS),
    WEDNESDAY("Wednesday", Workouts.LANDMINE_PRESS),
    THURSDAY("Thursday", Workouts.ROWS),
    FRIDAY("Friday", Workouts.BENCH_PRESS),
    SATURDAY("Saturday", Workouts.PULLUPS)
}

data class DayPlan(val day: Weekday, val workouts: List<String>) {
    val isRestDay get() = workouts.isEmpty()
}

// A day changes places when its leading edge passes the next row's midpoint.
internal fun dropIndex(heights: IntArray, from: Int, distance: Float): Int {
    val step = if (distance > 0) 1 else -1
    var remaining = kotlin.math.abs(distance)
    var index = from
    while (index + step in heights.indices) {
        val height = heights[index + step]
        if (height == 0 || remaining < height / 2f) break
        remaining -= height
        index += step
    }
    return index
}

data class WeekPlan private constructor(val days: List<DayPlan>) {
    operator fun get(day: Weekday) = days.first { it.day == day }

    fun edit(day: Weekday, text: String) = copy(
        days = days.map { if (it.day == day) DayPlan(day, parseWorkouts(text)) else it }
    )

    fun move(day: Weekday, toIndex: Int): WeekPlan {
        val reordered = days.toMutableList()
        reordered.remove(this[day])
        reordered.add(toIndex, this[day])
        return copy(days = reordered)
    }

    fun swap(first: Weekday, second: Weekday) = copy(
        days = days.map {
            when (it.day) {
                first -> it.copy(workouts = this[second].workouts)
                second -> it.copy(workouts = this[first].workouts)
                else -> it
            }
        }
    )

    // Store order separately so reordering never changes a weekday's assignment.
    fun toPreferences(): Map<String, String> = buildMap {
        put(ORDER, days.joinToString(",") { it.day.name })
        days.forEach { put(it.day.name, it.workouts.joinToString("\n")) }
    }

    companion object {
        private const val ORDER = "order"

        fun fromPreferences(values: Map<String, Any?> = emptyMap()): WeekPlan {
            val weekdays = Weekday.entries
            val byName = weekdays.associateBy { it.name }
            val order = (values[ORDER] as? String)?.split(",").orEmpty().mapNotNull(byName::get)
            return WeekPlan((order + weekdays).distinct().map { day ->
                val text = values[day.name] as? String ?: day.initialWorkout
                DayPlan(day, parseWorkouts(text))
            })
        }

        private fun parseWorkouts(text: String) =
            text.lines().map(String::trim).filter(String::isNotEmpty)
    }
}
