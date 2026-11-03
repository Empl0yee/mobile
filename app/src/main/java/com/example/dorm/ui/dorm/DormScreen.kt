package com.example.dorm.ui.dorm

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val DORMS = listOf("1", "6", "8")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DormScreen(onPick: (String) -> Unit) {
    Scaffold { pad ->
        Column(
            Modifier.padding(pad).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Choose your dormitory", style = MaterialTheme.typography.headlineMedium)
            Text("This is your sign-in. The administration of your dorm confirms who lives there.")
            DORMS.forEach { d ->
                Card(
                    onClick = { onPick(d) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Dom Studencki nr $d", style = MaterialTheme.typography.titleMedium)
                        Text("Politechnika Łódzka", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}