package com.example.dorm.ui.profile

import androidx.compose.foundation.layout.*
import com.example.dorm.data.remote.DemoSettings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.user.UserProfile
import com.example.dorm.ui.common.*
import com.example.dorm.ui.guide.GUIDE_STEP_COUNT

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onChangeDorm: () -> Unit,
    language: String = "en",
    onLanguage: (String) -> Unit = {},
    completed: Set<Int> = emptySet(),
    onGuide: () -> Unit = {}
) {
    val mode by DemoSettings.mode.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { CompactHeader(tr("My profile", "Mój profil")) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Avatar(profile.name)
            Text(
                profile.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                tr(
                    "✓ Verified resident · demo approval",
                    "✓ Zweryfikowany mieszkaniec · test"
                ),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(Modifier.weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(tr("Dormitory", "Akademik"))
                        Text("DS ${profile.dorm}", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                OutlinedCard(Modifier.weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(tr("Room", "Pokój"))
                        Text(profile.room, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            if ((1..GUIDE_STEP_COUNT).all { it in completed }) {
                ProfileRow(
                    tr("New resident guide", "Poradnik nowego mieszkańca"),
                    tr(
                        "All 6 steps completed · Review checklist",
                        "Ukończono 6 kroków · Zobacz listę"
                    ),
                    onGuide
                )
            }
            Text(
                tr("Settings", "Ustawienia"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(tr("Language", "Język"), fontWeight = FontWeight.Medium)
                    LanguagePicker(language, onLanguage)
                }
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("Demo network settings", "Testowe ustawienia sieci"),
                        fontWeight = FontWeight.Medium
                    )
                    listOf(
                        "online" to tr("Online", "Online"),
                        "offline" to tr("No connection", "Brak połączenia"),
                        "error" to tr("Failed request", "Błąd żądania"),
                        "invalid" to tr("Unexpected response", "Nieoczekiwana odpowiedź"),
                        "empty" to tr("Empty announcements", "Brak ogłoszeń")
                    ).forEach { (value, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = mode == value,
                                onClick = { DemoSettings.mode.value = value }
                            )
                            Text(label)
                        }
                    }
                }
            }
            ProfileRow(
                tr("Change dormitory", "Zmień akademik"),
                tr("Register in another dormitory", "Zarejestruj się w innym akademiku")
            ) {
                confirm = true
            }
            Text(
                "Dormitory App · 1.0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = {
            Text(tr("Change dormitory?", "Zmienić akademik?"))
        },
        text = {
            Text(
                tr(
                    "Your local profile and checklist will be reset.",
                    "Twój lokalny profil i lista zadań zostaną wyzerowane."
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    confirm = false
                    onChangeDorm()
                }
            ) {
                Text(tr("Change", "Zmień"))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirm = false }) {
                Text(tr("Cancel", "Anuluj"))
            }
        }
    )
}

@Composable
private fun ProfileRow(
    title: String,
    description: String,
    onClick: () -> Unit
) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Medium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
