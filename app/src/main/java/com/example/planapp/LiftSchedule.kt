package com.example.planapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.planapp.ui.theme.PlanappTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun LiftSchedule(plan: WeekPlan, today: Calendar, onChange: (WeekPlan) -> Unit) {
    val todayKey = Weekday.entries[today[Calendar.DAY_OF_WEEK] - Calendar.SUNDAY]
    var editing by rememberSaveable { mutableStateOf<Weekday?>(null) }
    var swapping by rememberSaveable { mutableStateOf(false) }
    var firstDay by rememberSaveable { mutableStateOf<Weekday?>(null) }
    val scroll = rememberScrollState()

    fun endSwap() {
        firstDay = null
        swapping = false
    }

    BackHandler(enabled = swapping) { endSwap() }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(scroll)
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground), null,
                        Modifier.size(36.dp).background(Color(0xFF4D46EB), RoundedCornerShape(11.dp))
                    )
                    Spacer(Modifier.width(11.dp))
                    Text(
                        stringResource(R.string.app_name),
                        fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp
                    )
                }
                Spacer(Modifier.height(18.dp))
                TodayCard(plan[todayKey], today) {
                    endSwap()
                    editing = todayKey
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (swapping) R.string.swap_workouts else R.string.weekly_schedule),
                        Modifier.weight(1f),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.45).sp
                    )
                    TextButton(onClick = { if (swapping) endSwap() else swapping = true }) {
                        if (!swapping) {
                            Icon(painterResource(R.drawable.ic_swap), null, Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(stringResource(if (swapping) R.string.cancel else R.string.swap))
                    }
                }
                if (swapping) {
                    val first = firstDay
                    Text(
                        if (first == null) stringResource(R.string.swap_first)
                        else stringResource(R.string.swap_second, first.title),
                        modifier = Modifier.padding(bottom = 12.dp),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium
                    )
                }
                DayList(
                    plan = plan, today = todayKey, scroll = scroll,
                    swapping = swapping, selectedDay = firstDay,
                    onClick = { day ->
                        val first = firstDay
                        when {
                            !swapping -> editing = day
                            first == null -> firstDay = day
                            first == day -> firstDay = null
                            else -> {
                                onChange(plan.swap(first, day))
                                endSwap()
                            }
                        }
                    },
                    onChange = onChange
                )
                if (!swapping) {
                    Text(
                        stringResource(R.string.schedule_hint),
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    editing?.let { day ->
        WorkoutEditor(
            day = plan[day],
            suggestions = (plan.days.flatMap { it.workouts } + Weekday.entries.map { it.initialWorkout }).distinct(),
            onDismiss = { editing = null },
            onSave = {
                onChange(plan.edit(day, it))
                editing = null
            }
        )
    }
}

@Composable
private fun TodayCard(day: DayPlan, date: Calendar, onClick: () -> Unit) {
    val dateLabel = remember(date) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date.time) }
    val workout = day.workouts.firstOrNull() ?: stringResource(R.string.rest_day)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF352FC1), Color(0xFF6156F4))))
            .clickable(onClickLabel = stringResource(R.string.edit_workout), onClick = onClick)
    ) {
        Image(
            painterResource(R.drawable.training), null,
            Modifier.matchParentSize().wrapContentSize(Alignment.CenterEnd)
                .fillMaxWidth(0.44f).heightIn(max = 190.dp)
        )
        Column(
            Modifier.fillMaxWidth(0.56f).padding(start = 19.dp, top = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "${stringResource(R.string.today)}  •  $dateLabel".uppercase(),
                color = Color(0xFFC4FFEE), fontWeight = FontWeight.Bold,
                fontSize = 12.sp, letterSpacing = 1.sp
            )
            Spacer(Modifier.height(5.dp))
            Text(
                workout, fontSize = if (workout.length > 16) 22.sp else 27.sp,
                lineHeight = 29.sp, fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp, color = Color.White,
                maxLines = 3, overflow = TextOverflow.Ellipsis
            )
            val extra = day.workouts.size - 1
            if (extra > 0) {
                Text(
                    pluralStringResource(R.plurals.extra_workouts, extra, extra),
                    style = MaterialTheme.typography.bodyMedium, color = Color.White
                )
            }
            Spacer(Modifier.height(15.dp))
            Row(
                Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.width(7.dp))
                Text(
                    stringResource(R.string.edit_workout), color = Color.White,
                    fontSize = 14.sp, fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun LiftSchedulePreview() {
    PlanappTheme { LiftSchedule(WeekPlan.fromPreferences(), Calendar.getInstance()) {} }
}
