package com.efenlbnt.fitnesslog.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.R
import com.efenlbnt.fitnesslog.domain.model.ReminderSettings
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.NotificationSettingsClicked
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderDayToggled
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderTimeSelected
import com.efenlbnt.fitnesslog.ui.settings.SettingsUiEvent.ReminderToggled
import com.efenlbnt.fitnesslog.ui.theme.FitnessLogTheme
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

/**
 * The reminder switch; while it is on, also its days and time.
 *
 * @param notificationsOff Warns that no reminder can show and offers the system notification settings.
 */
@Composable
internal fun ReminderSection(
    reminder: ReminderSettings,
    notificationsOff: Boolean,
    onEvent: (SettingsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isTimeDialogVisible by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = stringResource(R.string.settings_reminder_header))
        SwitchSettingRow(
            title = stringResource(R.string.settings_reminder_title),
            description = stringResource(R.string.settings_reminder_description),
            checked = reminder.enabled,
            onCheckedChange = { onEvent(ReminderToggled(it)) },
        )
        if (reminder.enabled) {
            if (notificationsOff) NotificationsOffWarning(onSettingsClick = { onEvent(NotificationSettingsClicked) })
            ReminderDays(days = reminder.days, onDayClick = { onEvent(ReminderDayToggled(it)) })
            val locale = currentLocale()
            val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
            ValueSettingRow(
                title = stringResource(R.string.settings_reminder_time_title),
                value = formatReminderTime(reminder.time, locale, is24Hour),
                onClick = { isTimeDialogVisible = true },
            )
        }
    }
    if (isTimeDialogVisible) {
        ReminderTimeDialog(
            initialTime = reminder.time,
            onConfirm = {
                isTimeDialogVisible = false
                onEvent(ReminderTimeSelected(it))
            },
            onDismiss = { isTimeDialogVisible = false },
        )
    }
}

/** The reminder stays on, but nothing can be shown until notifications are allowed again. */
@Composable
private fun NotificationsOffWarning(onSettingsClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_reminder_notifications_off),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        TextButton(onClick = onSettingsClick) {
            Text(text = stringResource(R.string.settings_reminder_notifications_off_action))
        }
    }
}

/** One chip per day, in the locale's week order. Without any day nothing is scheduled, which a hint explains. */
@Composable
private fun ReminderDays(days: Set<DayOfWeek>, onDayClick: (DayOfWeek) -> Unit) {
    val locale = currentLocale()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_reminder_days_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            daysOfWeek(locale).forEach { day ->
                val fullName = day.getDisplayName(TextStyle.FULL, locale)
                FilterChip(
                    selected = day in days,
                    onClick = { onDayClick(day) },
                    label = { Text(text = day.getDisplayName(TextStyle.SHORT, locale)) },
                    // The short name alone ("Sa") is ambiguous for screen readers.
                    modifier = Modifier.semantics { contentDescription = fullName },
                )
            }
        }
        if (days.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_reminder_no_days),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ReminderSectionNotificationsOffPreview() {
    FitnessLogTheme(dynamicColor = false) {
        Surface {
            ReminderSection(
                reminder = ReminderSettings(
                    enabled = true,
                    days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                    time = LocalTime.of(18, 30),
                ),
                notificationsOff = true,
                onEvent = {},
            )
        }
    }
}
