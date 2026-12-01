package com.example.dorm.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.Booking
import com.example.dorm.data.UserProfile
import com.example.dorm.domain.BookingRules
import com.example.dorm.ui.common.MessageEffect
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    booking: Booking?,
    unread: Int,
    guideDone: Int,
    guideTotal: Int,
    syncMessage: String?,
    message: String?,
    onMessageShown: () -> Unit,
    onProfile: () -> Unit,
    onLaundry: () -> Unit,
    onNotices: () -> Unit,
    onGuide: () -> Unit,
    onCancel: () -> Unit,
    onDismissSync: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(message, snackbar, onMessageShown)
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(onPrimary)
                                .clearAndSetSemantics { }, // decorative
                            contentAlignment = Alignment.Center
                        ) {
                            Text(profile.name.take(1).uppercase(), color = primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text("DS ${profile.dorm} · Room ${profile.room}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                actions = { TextButton(onClick = onProfile) { Text("Profile", color = onPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primary, titleContentColor = onPrimary, actionIconContentColor = onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (syncMessage != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(syncMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = onDismissSync) { Text("OK") }
                    }
                }
            }
            BookingCard(profile, booking, onLaundry, onCancel)
            HomeTile("Laundry", "See all free slots", onLaundry)
            HomeTile(
                "Notice board",
                if (unread > 0) "$unread new from the administration" else "From the administration",
                onNotices
            )
            HomeTile("New resident guide", "$guideDone of $guideTotal steps done", onGuide)
        }
    }
}

@Composable
private fun BookingCard(
    profile: UserProfile,
    booking: Booking?,
    onLaundry: () -> Unit,
    onCancel: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Next laundry booking", style = MaterialTheme.typography.titleMedium)
            if (booking == null) {
                Text("No booking yet for room ${profile.room}.")
                Button(onClick = onLaundry, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("Book laundry")
                }
            } else {
                val day = BookingRules.dayLabel(LocalDate.parse(booking.date))
                Text("$day · ${BookingRules.range(booking.time)}", style = MaterialTheme.typography.titleLarge)
                if (!booking.synced) {
                    Text("Waiting for network – it will be confirmed when you are online.")
                }
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Cancel booking")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTile(title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
