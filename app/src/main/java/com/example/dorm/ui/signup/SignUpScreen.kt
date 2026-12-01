package com.example.dorm.ui.signup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.dorm.data.domain.Validation
import com.example.dorm.ui.common.*

@Composable
fun SignUpScreen(
    dorm: String,
    onSubmit: (String, String) -> Unit,
    onBack: () -> Unit = {},
    initialName: String = "",
    initialRoom: String = ""
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var room by rememberSaveable { mutableStateOf(initialRoom) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val nameOk = Validation.validName(name)
    val roomOk = Validation.validRoom(room)
    Scaffold(
        topBar = {
            CompactHeader(
                tr("Registration", "Rejestracja"),
                "DS $dorm",
                onBack
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tr("Your details", "Twoje dane"),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                tr(
                    "Enter your name and room number. Use fictional data for demonstrations.",
                    "Podaj imię i nazwisko oraz numer pokoju. Do demonstracji użyj fikcyjnych danych."
                )
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Full name", "Imię i nazwisko")) },
                singleLine = true,
                isError = tried && !nameOk,
                supportingText = {
                    if (tried && !nameOk) Text(tr("Enter 2–40 characters", "Wpisz 2–40 znaków"))
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = room,
                onValueChange = { room = it },
                label = { Text(tr("Room number", "Numer pokoju")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = tried && !roomOk,
                supportingText = {
                    if (tried && !roomOk) Text(tr("Example: 214 or 214A", "Przykład: 214 lub 214A"))
                },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    tried = true
                    if (nameOk && roomOk) onSubmit(name.trim(), room.trim().uppercase())
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(tr("Send for confirmation", "Wyślij do potwierdzenia"))
            }
        }
    }
}
