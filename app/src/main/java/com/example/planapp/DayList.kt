package com.example.planapp

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.isActive

private data class Drag(
    val index: Int, val startY: Float, val startScroll: Int, val distance: Float = 0f
) {
    fun offset(scroll: ScrollState) = distance + scroll.value - startScroll
}

@Composable
fun DayList(
    plan: WeekPlan,
    today: Weekday,
    scroll: ScrollState,
    swapping: Boolean,
    selectedDay: Weekday?,
    onClick: (Weekday) -> Unit,
    onChange: (WeekPlan) -> Unit
) {
    val handleY = remember { FloatArray(plan.days.size) }
    val heights = remember { IntArray(plan.days.size) }
    var drag by remember(plan, swapping) { mutableStateOf<Drag?>(null) }
    val offset = drag?.offset(scroll) ?: 0f
    val target = drag?.let { dropIndex(heights, it.index, offset) }
    val source = drag?.index
    val boundedOffset = if (source == null) 0f else {
        val above = (0 until source).sumOf { heights[it] }
        val below = (source + 1 until heights.size).sumOf { heights[it] }
        offset.coerceIn(-above.toFloat(), below.toFloat())
    }

    // Keep the handle under the finger while scrolling near either screen edge.
    val view = LocalView.current
    val edge = with(LocalDensity.current) { 76.dp.toPx() }
    LaunchedEffect(drag?.index) {
        if (drag == null) return@LaunchedEffect
        while (isActive) {
            withFrameNanos { }
            val current = drag ?: break
            val finger = current.startY + current.distance
            val overflow = finger - finger.coerceIn(edge, maxOf(edge, view.height - edge))
            if (overflow != 0f) scroll.scrollBy(overflow * 0.18f)
        }
    }

    Column(Modifier.clip(RoundedCornerShape(21.dp)).background(MaterialTheme.colorScheme.surface)) {
        plan.days.forEachIndexed { index, item ->
            val moving = source == index
            val shift = when {
                source == null || target == null -> 0f
                index > source && index <= target -> -heights[source].toFloat()
                index < source && index >= target -> heights[source].toFloat()
                else -> 0f
            }
            val translation by animateFloatAsState(shift, tween(if (drag == null) 0 else 130), label = "Day position")
            val highlighted = if (swapping) item.day == selectedDay else item.day == today
            val colors = MaterialTheme.colorScheme
            Column(
                Modifier.fillMaxWidth().onSizeChanged { heights[index] = it.height }
                    .zIndex(if (moving) 1f else 0f)
                    .graphicsLayer {
                        translationY = when {
                            moving -> boundedOffset
                            source == null -> 0f
                            else -> translation
                        }
                        shadowElevation = if (moving) 8.dp.toPx() else 0f
                    }
                    .background(if (highlighted || moving) colors.primaryContainer else colors.surface)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DayDetails(
                        item, isToday = item.day == today, highlighted = highlighted, swapping = swapping,
                        modifier = Modifier.weight(1f), onClick = { onClick(item.day) }
                    )
                    if (!swapping) {
                        MoveHandle(
                            day = item.day, index = index,
                            onMove = { onChange(plan.move(item.day, it)) },
                            modifier = Modifier.pointerInput(plan) {
                                detectVerticalDragGestures(
                                    onDragStart = { drag = Drag(index, handleY[index] + it.y, scroll.value) },
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        drag = drag?.let { it.copy(distance = it.distance + amount) }
                                    },
                                    onDragCancel = { drag = null },
                                    onDragEnd = {
                                        // Read the final gesture even if no frame was drawn before release.
                                        val end = drag?.let { dropIndex(heights, index, it.offset(scroll)) }
                                        drag = null
                                        if (end != null && end != index) onChange(plan.move(item.day, end))
                                    }
                                )
                            }.onGloballyPositioned { handleY[index] = it.positionInRoot().y }
                        )
                    }
                }
                if (index != plan.days.lastIndex) {
                    HorizontalDivider(Modifier.padding(start = 69.dp), color = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun DayDetails(
    item: DayPlan,
    isToday: Boolean,
    highlighted: Boolean,
    swapping: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val action = if (swapping) stringResource(R.string.swap_workouts)
        else stringResource(R.string.edit_day, item.day.title)
    Row(
        modifier.semantics { if (swapping) selected = highlighted }
            .clickable(onClickLabel = action, onClick = onClick)
            .heightIn(min = 68.dp).padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WorkoutIcon(item, highlighted)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            val label = if (isToday) "${item.day.title}  •  ${stringResource(R.string.today)}" else item.day.title
            Text(
                label, fontSize = 13.sp, lineHeight = 18.sp,
                color = if (isToday) colors.primary else colors.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                if (item.isRestDay) stringResource(R.string.rest_day) else item.workouts.joinToString("  ·  "),
                color = colors.onSurface, fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp,
                maxLines = 4, overflow = TextOverflow.Ellipsis
            )
        }
        if (swapping) {
            RadioButton(selected = highlighted, onClick = null, modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun MoveHandle(day: Weekday, index: Int, onMove: (Int) -> Unit, modifier: Modifier) {
    var expanded by remember(day) { mutableStateOf(false) }
    val last = Weekday.entries.lastIndex
    Box {
        IconButton(onClick = { expanded = true }, modifier = modifier) {
            Icon(
                painterResource(R.drawable.ic_grip), stringResource(R.string.move_day, day.title),
                tint = MaterialTheme.colorScheme.outline
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun option(label: Int, position: Int) {
                DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                    expanded = false
                    onMove(position)
                })
            }
            if (index > 1) option(R.string.move_top, 0)
            if (index > 0) option(R.string.move_up, index - 1)
            if (index < last) option(R.string.move_down, index + 1)
            if (index < last - 1) option(R.string.move_bottom, last)
        }
    }
}

@Composable
private fun WorkoutIcon(item: DayPlan, highlighted: Boolean) {
    val (icon, accent) = when (item.workouts.firstOrNull()) {
        null -> R.drawable.ic_rest to Color(0xFF6D7793)
        Workouts.ROWS -> R.drawable.ic_rows to Color(0xFF6352E2)
        Workouts.BENCH_PRESS -> R.drawable.ic_bench to Color(0xFF117C69)
        Workouts.PULLUPS -> R.drawable.ic_pullups to Color(0xFF2C6FDD)
        Workouts.LANDMINE_PRESS -> R.drawable.ic_landmine to Color(0xFFD9612C)
        else -> R.drawable.ic_workout to Color(0xFF6352E2)
    }
    val ink = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(accent, Color.White, 0.45f) else accent
    Box(
        Modifier.size(42.dp).background(
            if (highlighted) MaterialTheme.colorScheme.primary else ink.copy(alpha = 0.11f),
            RoundedCornerShape(13.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon), null,
            tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else ink
        )
    }
}
