package com.johnmanko.app.steamboat.ui.thread

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.johnmanko.app.steamboat.R
import com.johnmanko.app.steamboat.domain.ScheduledSend
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleMessageDialog(
    onDismiss: () -> Unit,
    onSchedule: (Long) -> Unit,
    initialSendAt: Long? = null,
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val initial = initialSendAt?.let { Instant.ofEpochMilli(it).atZone(zone) }
    var pickingTime by remember { mutableStateOf(false) }
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = (initial?.toLocalDate() ?: today)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
        selectableDates = futureDates(today),
    )
    val now = remember { java.time.LocalTime.now(zone) }
    val timeState = rememberTimePickerState(
        initialHour = initial?.hour ?: now.hour,
        initialMinute = initial?.minute ?: now.minute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    val confirmLabel = if (initialSendAt != null) R.string.pin_note_save else R.string.schedule_confirm
    val timeTitle = if (initialSendAt != null) R.string.schedule_edit else R.string.schedule_message
    val selectedDay = dateState.selectedDateMillis
    val sendAt = selectedDay?.let {
        ScheduledSend.future(it, timeState.hour, timeState.minute, System.currentTimeMillis(), zone)
    }
    if (!pickingTime) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = { pickingTime = true },
                    enabled = selectedDay != null,
                ) {
                    Text(stringResource(R.string.schedule_next))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = dateState)
        }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(
                    onClick = { sendAt?.let(onSchedule) },
                    enabled = sendAt != null,
                ) {
                    Text(stringResource(confirmLabel))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.back)) }
            },
            title = { Text(stringResource(timeTitle)) },
            text = {
                Column {
                    TimePicker(state = timeState)
                    if (sendAt == null) {
                        Text(
                            stringResource(R.string.schedule_past),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private fun futureDates(today: LocalDate): SelectableDates = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return !date.isBefore(today)
    }

    override fun isSelectableYear(year: Int): Boolean = year >= today.year
}

fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarm = context.getSystemService(AlarmManager::class.java) ?: return false
    return alarm.canScheduleExactAlarms()
}

fun requestExactAlarm(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = android.net.Uri.parse("package:${context.packageName}")
    }
    runCatching { context.startActivity(intent) }
}
