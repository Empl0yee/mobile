package com.example.dorm.ui.waiting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dorm.ui.common.Banner

@Composable
fun WaitingScreen(
    dorm: String,
    rejected: Boolean,
    offline: Boolean,
    onRefresh: () -> Unit,
    onEdit: () -> Unit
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
                else "The administration of DS $dorm is checking your name and room. This screen updates by itself.",
                textAlign = TextAlign.Center
            )
            if (offline) Banner("No connection – we will keep trying.")
            if (rejected) {
                Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Edit my details") }
            } else {
                OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Refresh status")
                }
            }
        }
    }
}
