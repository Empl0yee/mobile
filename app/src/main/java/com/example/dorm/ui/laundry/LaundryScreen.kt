package com.example.dorm.ui.laundry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.dorm.data.Booking
import com.example.dorm.data.UserProfile
import com.example.dorm.domain.BookingRules
import com.example.dorm.ui.common.Banner
import com.example.dorm.ui.common.MessageEffect
import com.example.dorm.ui.common.ScreenScaffold
import com.example.dorm.ui.nav.AppViewModel
import java.time.LocalDate

@Composable
fun LaundryScreen(
    profile: UserProfile,
    booking: Booking?,
    slots: AppViewModel.SlotsUi,
    dayOffset: Int,
    message: String?,
    onSelectDay: (Int) -> Unit,
    onBook: (String) -> Unit,
    onMessageShown: () -> Unit,
    onBack: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(message, snackbar, onMessageShown)
    var confirmTime by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val date = today.plusDays(dayOffset.toLong())
    val dayText = BookingRules.dayLabel(date, today)

    ScreenScaffold("Laundry", onBack, snackbar) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("2-hour slots, one booking per room (sample setup).") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0 until BookingRules.DAYS_AHEAD).forEach { i ->
                        FilterChip(
                            selected = i == dayOffset,
                            onClick = { onSelectDay(i) },
                            label = { Text(BookingRules.dayLabel(today.plusDays(i.toLong()), today)) }
                        )
                    }
                }
            }
            if (slots.fromCache) {
                item {
                    Banner(
                        if (slots.noData) "No connection and no saved slots for this day."
                        else "No connection – showing saved slots. A booking will be confirmed when you are online."
                    )
                }
            }
            if (slots.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            items(BookingRules.TIMES) { t ->
                val mine = booking != null && booking.date == date.toString() && booking.time == t
                val passed = dayOffset == 0 && BookingRules.slotPassed(date, t, System.currentTimeMillis())
                val taken = t in slots.taken
                SlotRow(
                    range = BookingRules.range(t),
                    status = when {
                        mine -> "Your booking"
                        taken -> "All washers taken"
                        passed -> "Already started"
                        else -> "Free"
                    },
                    action = when {
                        mine -> "Yours"
                        taken -> "Full"
                        passed -> "Passed"
                        else -> null
                    },
                    bookDescription = "Book ${BookingRules.range(t)} on $dayText",
                    onBook = { confirmTime = t }
                )
            }
        }
    }

    confirmTime?.let { t ->
        AlertDialog(
            onDismissRequest = { confirmTime = null },
            title = { Text("Book this slot?") },
            text = { Text("$dayText, ${BookingRules.range(t)}, room ${profile.room}.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmTime = null
                    onBook(t)
                }) { Text("Book slot") }
            },
            dismissButton = { TextButton(onClick = { confirmTime = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SlotRow(
    range: String,
    status: String,
    action: String?,
    bookDescription: String,
    onBook: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(range, style = MaterialTheme.typography.titleMedium)
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }
            if (action != null) {
                Text(action, style = MaterialTheme.typography.labelLarge)
            } else {
                Button(onClick = onBook, modifier = Modifier.semantics { contentDescription = bookDescription }) {
                    Text("Book")
                }
            }
        }
    }
}
