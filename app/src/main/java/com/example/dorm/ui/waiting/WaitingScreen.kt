package com.example.dorm.ui.waiting
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dorm.ui.common.*

@Composable
fun WaitingScreen(
    dorm: String,
    rejected: Boolean,
    onEdit: () -> Unit,
    onSimulateApproval: () -> Unit,
    onBack: () -> Unit = {},
    networkError: Boolean = false
) {
    Scaffold(
        topBar = {
            CompactHeader(
                tr("Confirmation", "Potwierdzenie"),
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (rejected) tr("Request not accepted", "Wniosek odrzucony") else tr("Waiting for confirmation", "Oczekiwanie na potwierdzenie"),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                if (rejected) tr(
                    "Check your details and try again.",
                    "Sprawdź dane i spróbuj ponownie."
                ) else tr(
                    "Demo registration is checked automatically.",
                    "Wniosek testowy jest sprawdzany automatycznie."
                ),
                textAlign = TextAlign.Center
            )
            if (rejected) Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                Text(tr("Edit my details", "Edytuj dane"))
            }
            else {
                CircularProgressIndicator()
                if (networkError) Text(
                    tr(
                        "Demo network unavailable. Retrying…",
                        "Brak połączenia testowego. Ponawianie…"
                    ),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
