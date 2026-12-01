package com.example.dorm.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.dorm.data.UserProfile
import com.example.dorm.ui.common.ScreenScaffold

@Composable
fun ProfileScreen(
    profile: UserProfile,
    simulateOffline: Boolean,
    onBack: () -> Unit,
    onChangeDorm: () -> Unit,
    onToggleOffline: (Boolean) -> Unit
) {
    var confirm by remember { mutableStateOf(false) }
    ScreenScaffold("Profile", onBack) { pad ->
        Column(
            Modifier.padding(pad).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Name: ${profile.name}")
            Text("Dormitory: Dom Studencki nr ${profile.dorm}")
            Text("Room: ${profile.room}")
            Text("Status: Confirmed by administration")

            Text("Demo", style = MaterialTheme.typography.titleMedium)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .toggleable(value = simulateOffline, role = Role.Switch, onValueChange = onToggleOffline),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Simulate no network")
                Switch(checked = simulateOffline, onCheckedChange = null)
            }

            OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Change dormitory")
            }
            Text("A new dorm means a new confirmation by its administration.")
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Change dormitory?") },
            text = { Text("Your saved data on this phone will be cleared and you will sign up again.") },
            confirmButton = { TextButton(onClick = onChangeDorm) { Text("Change") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}
