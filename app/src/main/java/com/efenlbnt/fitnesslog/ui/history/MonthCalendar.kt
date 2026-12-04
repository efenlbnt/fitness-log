package com.efenlbnt.fitnesslog.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatSkeleton
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

private const val DAYS_PER_WEEK = 7

private val DayCellHeight = 48.dp
private val DayCircleSize = 40.dp
private val WorkoutDotSize = 6.dp

/**
 * The days of [month] in weeks starting on [firstDayOfWeek]. Each week has 7 entries; days outside the month
 * (padding of the first and last week) are `null`.
 */
internal fun monthWeeks(month: YearMonth, firstDayOfWeek: DayOfWeek): List<List<LocalDate?>> {
    val leading = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + DAYS_PER_WEEK) % DAYS_PER_WEEK
    val days = List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return days.chunked(DAYS_PER_WEEK).map { week -> week + List(DAYS_PER_WEEK - week.size) { null } }
}

/**
 * Month calendar: month title with previous/next arrows, weekday names (the first day of the week follows the
 * locale) and the days, with [workoutDays] marked by a dot, [today] outlined and [selectedDay] filled.
 */
@Composable
internal fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    selectedDay: LocalDate?,
    workoutDays: Set<LocalDate>,
    canGoToNextMonth: Boolean,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPreviousMonthClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.history_previous_month),
                )
            }
            Text(
                text = formatSkeleton(month, "yMMMM", locale),
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = onNextMonthClick, enabled = canGoToNextMonth) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.history_next_month),
                )
            }
        }
        // Each day cell reads out its full date, so the weekday header is hidden from accessibility services.
        Row(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp).clearAndSetSemantics {}) {
            repeat(DAYS_PER_WEEK) { index ->
                Text(
                    text = firstDayOfWeek.plus(index.toLong()).getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        monthWeeks(month, firstDayOfWeek).forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        DayCell(
                            date = date,
                            isToday = date == today,
                            isSelected = date == selectedDay,
                            hasWorkout = date in workoutDays,
                            onClick = { onDayClick(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    hasWorkout: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val locale = currentLocale()
    val description = listOfNotNull(
        formatFullDate(date, locale),
        stringResource(R.string.history_day_today).takeIf { isToday },
        stringResource(R.string.history_day_has_workout).takeIf { hasWorkout },
    ).joinToString(", ")
    val contentColor = when {
        isSelected -> colors.onPrimary
        isToday -> colors.primary
        else -> colors.onSurface
    }
    Box(
        modifier = modifier
            .height(DayCellHeight)
            .clickable(
                interactionSource = null,
                indication = ripple(bounded = false, radius = DayCellHeight / 2),
                onClick = onClick,
            )
            .clearAndSetSemantics {
                contentDescription = description
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(DayCircleSize)
                .clip(CircleShape)
                .background(if (isSelected) colors.primary else Color.Transparent)
                .then(if (isToday && !isSelected) Modifier.border(1.dp, colors.primary, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                fontWeight = if (isToday || isSelected) FontWeight.Bold else null,
            )
            if (hasWorkout) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .size(WorkoutDotSize)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.onPrimary else colors.primary),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MonthCalendarPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            MonthCalendar(
                month = YearMonth.of(2026, 12),
                today = LocalDate.of(2026, 12, 18),
                selectedDay = LocalDate.of(2026, 12, 9),
                workoutDays = setOf(1, 4, 9, 11, 15, 18).mapTo(HashSet()) { LocalDate.of(2026, 12, it) },
                canGoToNextMonth = false,
                onPreviousMonthClick = {},
                onNextMonthClick = {},
                onDayClick = {},
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}
