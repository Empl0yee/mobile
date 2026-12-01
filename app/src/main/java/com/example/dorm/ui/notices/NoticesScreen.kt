package com.example.dorm.ui.notices

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.Notice
import com.example.dorm.ui.common.Banner
import com.example.dorm.ui.common.ScreenScaffold

@Composable
fun NoticesScreen(notices: List<Notice>, offline: Boolean, onBack: () -> Unit) {
    ScreenScaffold("Notice board", onBack) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("Messages from the administration of your dorm.") }
            if (offline) item { Banner("No connection – showing saved notices.") }
            if (notices.isEmpty()) item { Text("No notices yet.") }
            items(notices, key = { it.id }) { n ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            (if (n.read) "" else "New · ") + n.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(n.body)
                        Text(n.whenText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
