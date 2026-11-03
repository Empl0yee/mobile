package com.example.dorm.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dorm.data.user.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(profile: UserProfile, onBack: () -> Unit, onChangeDorm: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Profile") }, navigationIcon = {
            TextButton(onClick = onBack) { Text("Back") }
        })
    }) { pad ->
        Column(Modifier.padding(pad).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Name: ${profile.name}")
            Text("Dormitory: Dom Studencki nr ${profile.dorm}")
            Text("Room: ${profile.room}")
            Text("Status: Confirmed by administration")
            OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Change dormitory")
            }
            Text("A new dorm means a new confirmation by its administration.")
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Change dormitory?") },
            text = { Text("You will need to sign up and be confirmed again.") },
            confirmButton = { TextButton(onClick = onChangeDorm) { Text("Change") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
        )
    }
}