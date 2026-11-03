package com.example.dorm.ui.waiting

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun WaitingScreen(
    dorm: String,
    rejected: Boolean,
    onEdit: () -> Unit,
    onSimulateApproval: () -> Unit
) {
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).padding(20.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (rejected) "Request not accepted" else "Waiting for confirmation",
                style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center
            )
            Text(
                if (rejected) "The administration could not match your details. Check your name and room and try again."
                else "The administration of DS $dorm is checking your name and room.",
                textAlign = TextAlign.Center
            )
            if (rejected) {
                Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Edit my details")
                }
            } else {
                // DEBUG: remove when the real server sets the status
                OutlinedButton(onClick = onSimulateApproval, modifier = Modifier.fillMaxWidth()) {
                    Text("DEBUG: simulate admin approval")
                }
            }
        }
    }
}