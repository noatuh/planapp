package com.example.planapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.planapp.ui.theme.PlanappTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class LiftScheduleTest {
    @get:Rule val compose = createComposeRule()

    private var plan by mutableStateOf(WeekPlan.fromPreferences())

    @Before
    fun showSchedule() {
        val monday = Calendar.getInstance().apply { set(2025, Calendar.JANUARY, 13) }
        compose.setContent {
            PlanappTheme { LiftSchedule(plan, monday) { plan = it } }
        }
    }

    @Test
    fun editMultipleWorkoutsAndCancelRestDay() {
        compose.onNodeWithText("Edit workout").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Squats\nRunning")
        compose.onNodeWithText("Save changes").performClick()
        compose.onNodeWithText("Squats  ·  Running").assertExists()
        compose.onNodeWithText("Edit workout").performClick()
        compose.onNodeWithText("Rest day").performClick()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle {
            assertEquals(listOf("Squats", "Running"), plan[Weekday.MONDAY].workouts)
        }
    }

    @Test
    fun swapWithRestDayUpdatesToday() {
        compose.onNodeWithText("Sunday").performScrollTo().performClick()
        compose.onNodeWithText("Rest day").performClick()
        compose.onNodeWithText("Save changes").performClick()
        compose.onNodeWithText("Swap").performScrollTo().performClick()
        compose.onNodeWithText("Sunday").performScrollTo().performClick()
        compose.onNodeWithText("Monday  •  Today").performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(plan[Weekday.MONDAY].isRestDay)
            assertEquals(listOf("Bench Press"), plan[Weekday.SUNDAY].workouts)
        }
    }

    @Test
    fun reorderByTouchAndByMenu() {
        compose.onNodeWithContentDescription("Move Sunday").performScrollTo().performTouchInput {
            swipe(center, center + Offset(0f, height * 1.5f), 400)
        }
        compose.runOnIdle { assertEquals(Weekday.MONDAY, plan.days.first().day) }
        compose.onNodeWithContentDescription("Move Sunday").performScrollTo().performClick()
        compose.onNodeWithText("Move up").performClick()
        compose.runOnIdle { assertEquals(Weekday.SUNDAY, plan.days.first().day) }
    }
}
