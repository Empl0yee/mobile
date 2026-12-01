package com.example.dorm.ui.signup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.dorm.domain.Validation

@Composable
fun SignUpScreen(dorm: String, busy: Boolean, error: String?, onSubmit: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var room by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val nameOk = Validation.validName(name)
    val roomOk = Validation.validRoom(room)

    Scaffold { pad ->
        Column(
            Modifier.padding(pad).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("DS $dorm", style = MaterialTheme.typography.labelLarge)
            Text("Who are you?", style = MaterialTheme.typography.headlineMedium)
            Text("We only ask for your name and room number. The administration checks them against the dorm list.")
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("Name") }, singleLine = true,
                isError = tried && !nameOk,
                supportingText = { if (tried && !nameOk) Text("Enter 2–40 characters") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = room, onValueChange = { room = it },
                label = { Text("Room number") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = tried && !roomOk,
                supportingText = { if (tried && !roomOk) Text("Example: 214 or 214A") },
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            Button(
                onClick = {
                    tried = true
                    if (nameOk && roomOk) onSubmit(name.trim(), room.trim().uppercase())
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(if (busy) "Sending…" else "Send for confirmation") }
        }
    }
}
