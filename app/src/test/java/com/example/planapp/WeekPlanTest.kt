package com.example.planapp

import com.example.planapp.Weekday.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeekPlanTest {
    private val initial = WeekPlan.fromPreferences()

    @Test
    fun defaultPlanKeepsOriginalWorkouts() {
        assertEquals(Weekday.entries, initial.days.map { it.day })
        assertEquals(
            listOf("Chest Supported Rows", "Bench Press", "Pullups", "Landmine Press",
                "Chest Supported Rows", "Bench Press", "Pullups"),
            initial.days.map { it.workouts.single() }
        )
    }

    @Test
    fun editsRestDaysAndOrderSurviveReload() {
        val plan = initial.edit(FRIDAY, "  Squat\n\n Run, 5 km \n")
            .edit(MONDAY, "").move(FRIDAY, 0).move(SUNDAY, 6)
        val restored = WeekPlan.fromPreferences(plan.toPreferences())

        assertEquals(plan, restored)
        assertEquals(listOf(FRIDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, SATURDAY, SUNDAY),
            restored.days.map { it.day })
        assertEquals(listOf("Squat", "Run, 5 km"), restored[FRIDAY].workouts)
        assertTrue(restored[MONDAY].isRestDay)
        assertEquals(initial[SUNDAY], restored[SUNDAY])
    }

    @Test
    fun swapDoesNotReorderDaysOrOverwriteTheSecondWorkout() {
        val plan = initial.edit(MONDAY, "Squat\nLunges").move(MONDAY, 6)
        val swapped = plan.swap(SUNDAY, MONDAY)
        assertEquals(plan.days.map { it.day }, swapped.days.map { it.day })
        assertEquals(plan[MONDAY].workouts, swapped[SUNDAY].workouts)
        assertEquals(plan[SUNDAY].workouts, swapped[MONDAY].workouts)
        assertEquals(plan, swapped.swap(MONDAY, SUNDAY))
    }

    @Test
    fun restoresMissingDaysAndIgnoresUnknownOrDuplicateNames() {
        val plan = WeekPlan.fromPreferences(mapOf("order" to "FRIDAY,INVALID,FRIDAY"))
        assertEquals(FRIDAY, plan.days.first().day)
        assertEquals(initial.days.toSet(), plan.days.toSet())
        assertEquals(7, plan.days.size)
    }

    @Test
    fun draggingUsesNeighborsOfDifferentHeightsAndStopsAtEnds() {
        val heights = intArrayOf(60, 80, 120, 70)
        assertEquals(1, dropIndex(heights, 1, 59f))
        assertEquals(2, dropIndex(heights, 1, 60f))
        assertEquals(3, dropIndex(heights, 1, 500f))
        assertEquals(2, dropIndex(heights, 3, -159f))
        assertEquals(1, dropIndex(heights, 3, -160f))
        assertEquals(0, dropIndex(heights, 3, -500f))
    }
}
