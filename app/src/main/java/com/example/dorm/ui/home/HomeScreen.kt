package com.example.dorm.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.user.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    onProfile: () -> Unit,
    onLaundry: () -> Unit,
    onNotices: () -> Unit,
    onGuide: () -> Unit
) {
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
                            Text(
                                profile.name.take(1).uppercase(),
                                color = primary, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "DS ${profile.dorm} · Room ${profile.room}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                actions = { TextButton(onClick = onProfile) { Text("Profile", color = onPrimary) } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primary, titleContentColor = onPrimary
                )
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Frontend 2 replaces this placeholder with the real booking card
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Next laundry booking", style = MaterialTheme.typography.titleMedium)
                    Text("No booking yet for room ${profile.room}.")
                }
            }
            HomeTile("Laundry", "See all free slots", onLaundry)
            HomeTile("Notice board", "From the administration", onNotices)
            HomeTile("New resident guide", "Your first week", onGuide)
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