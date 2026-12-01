package com.example.dorm.ui.dorm
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dorm.ui.common.*

@Composable
fun DormScreen(
    onPick: (String) -> Unit,
    language: String = "en",
    onLanguage: (String) -> Unit = {}
) {
    Scaffold(topBar = { CompactHeader(tr("Dormitory", "Akademik")) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LanguagePicker(language, onLanguage)
            Text(
                tr("Choose your dormitory", "Wybierz akademik"),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                tr(
                    "The administration confirms who lives in the dormitory.",
                    "Administracja potwierdza, kto mieszka w akademiku."
                )
            )
            listOf("1", "6", "8").forEach { d ->
                OutlinedCard(onClick = { onPick(d) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Dom Studencki nr $d", style = MaterialTheme.typography.titleMedium)
                        Text("Politechnika Łódzka")
                    }
                }
            }
        }
    }
}
