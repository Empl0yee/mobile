package com.example.dorm.ui.server

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import com.example.dorm.R
import com.example.dorm.data.server.isBookableDate
import com.example.dorm.data.server.weekStart
import com.example.dorm.ui.common.LocalLanguage
import com.example.dorm.ui.common.tr
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ServerWeekCalendar(
    selectedDay: LocalDate,
    today: LocalDate,
    enabled: Boolean,
    residentLimits: Boolean,
    onSelect: (LocalDate) -> Unit
) {
    val monday = weekStart(selectedDay)
    val end = YearMonth.from(today).atEndOfMonth()
    val locale = if (LocalLanguage.current == "pl") Locale.forLanguageTag("pl-PL") else Locale.UK
    val dateFormat = DateTimeFormatter.ofPattern("dd MMM", locale)
    val weekdayFormat = DateTimeFormatter.ofPattern("EEE", locale)
    val prev = tr("Previous week", "Poprzedni tydzień")
    val next = tr("Next week", "Następny tydzień")
    fun moveWeek(delta: Long) {
        val first = monday.plusWeeks(delta)
        val target = if (residentLimits) maxOf(first, today) else first.plusDays((selectedDay.dayOfWeek.value - 1).toLong())
        if (!residentLimits || (isBookableDate(target, today) && target <= first.plusDays(6))) onSelect(target)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { moveWeek(-1) }, enabled = enabled && (!residentLimits || monday > weekStart(today)),
                modifier = Modifier.size(48.dp).semantics { contentDescription = prev }, contentPadding = PaddingValues(0.dp)) {
                Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${monday.format(dateFormat)} – ${monday.plusDays(6).format(dateFormat)}", fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(tr("Select a day", "Wybierz dzień"), style = MaterialTheme.typography.labelSmall)
            }
            Button(onClick = { moveWeek(1) }, enabled = enabled && (!residentLimits || monday < weekStart(end)),
                modifier = Modifier.size(48.dp).semantics { contentDescription = next }, contentPadding = PaddingValues(0.dp)) {
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0L..6L).forEach { offset ->
                val day = monday.plusDays(offset)
                val visible = !residentLimits || YearMonth.from(day) == YearMonth.from(today)
                val allowed = !residentLimits || isBookableDate(day, today)
                val current = day == selectedDay && allowed
                val colors = MaterialTheme.colorScheme
                if (!visible) Spacer(Modifier.weight(1f)) else Surface(
                    onClick = { onSelect(day) }, enabled = enabled && allowed,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = MaterialTheme.shapes.small,
                    color = if (current) colors.primary else colors.surfaceVariant,
                    contentColor = if (current) colors.onPrimary else if (allowed) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = .45f)
                ) {
                    Column(Modifier.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(day.format(weekdayFormat), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        Text(day.dayOfMonth.toString(), fontWeight = if (current) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}
