package ir.ac.kut.farnama

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.ac.kut.farnama.ui.theme.FarnamaAccent
import ir.ac.kut.farnama.ui.theme.OnFarnamaAccent
import java.util.Locale

private val months = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)
private val persian = Locale.forLanguageTag("fa-IR")

private fun jalaliCalendar() = Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

internal fun jalaliWeekday(date: String): String {
    if (date.isEmpty()) return ""
    val (year, month, day) = date.split('/').map { it.toInt() }
    val calendar = jalaliCalendar()
    calendar.set(year, month - 1, day, 12, 0)
    val weekdays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    return weekdays[calendar.get(Calendar.DAY_OF_WEEK) % 7]
}

@Composable
internal fun JalaliDatePicker(
    date: String,
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val calendar = remember { jalaliCalendar() }
    var pendingDate by rememberSaveable(date) {
        mutableStateOf(date.ifEmpty {
            String.format(persian, "%04d/%02d/%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH))
        })
    }
    val (pendingYear, pendingMonth, pendingDay) = remember(pendingDate) {
        pendingDate.split('/').map { it.toInt() }
    }
    val preview = remember(pendingDate) {
        String.format(persian, "%s، %d %s %d", jalaliWeekday(pendingDate),
            pendingDay, months[pendingMonth - 1], pendingYear)
    }
    var page by rememberSaveable(date) { mutableIntStateOf(pendingYear * 12 + pendingMonth - 1) }
    val year = page / 12
    val month = page % 12
    val (offset, days) = remember(page) {
        calendar.set(year, month, 1)
        // ICU numbers Sunday as 1 and Saturday as 7.
        calendar.get(Calendar.DAY_OF_WEEK) % 7 to calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                Text(title, Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium)
                Text(
                    preview,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { page-- }) { Text("ماه قبل") }
                    Text(String.format(persian, "%s %d", months[month], year))
                    TextButton(onClick = { page++ }) { Text("ماه بعد") }
                }
                Row {
                    for (name in listOf("ش", "ی", "د", "س", "چ", "پ", "ج")) {
                        Text(name, Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
                repeat(6) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { weekday ->
                            val day = week * 7 + weekday - offset + 1
                            val cell = Modifier.weight(1f).height(48.dp)
                            if (day in 1..days) {
                                val highlight = year == pendingYear && month + 1 == pendingMonth && day == pendingDay
                                TextButton(
                                    onClick = {
                                        pendingDate = String.format(persian, "%04d/%02d/%02d", year, month + 1, day)
                                    },
                                    modifier = cell.semantics { selected = highlight },
                                    contentPadding = PaddingValues(0.dp),
                                    colors = if (highlight) ButtonDefaults.textButtonColors(
                                        containerColor = FarnamaAccent, contentColor = OnFarnamaAccent
                                    ) else ButtonDefaults.textButtonColors()
                                ) {
                                    Text(String.format(persian, "%d", day))
                                }
                            } else Spacer(cell)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("انصراف") }
                    Button(
                        onClick = { onSelect(pendingDate) },
                        colors = ButtonDefaults.buttonColors(FarnamaAccent, OnFarnamaAccent)
                    ) { Text(confirmLabel) }
                }
            }
        }
    }
}
