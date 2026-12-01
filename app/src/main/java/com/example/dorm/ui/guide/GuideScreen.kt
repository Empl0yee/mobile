package com.example.dorm.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.dorm.domain.GuideContent
import com.example.dorm.ui.common.ScreenScaffold

@Composable
fun GuideScreen(checked: List<Boolean>, onToggle: (Int) -> Unit, onBack: () -> Unit) {
    ScreenScaffold("New resident guide", onBack) { pad ->
        Column(
            Modifier.padding(pad).padding(18.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Your first week, step by step (sample content). Your ticks are saved on this phone.")
            Text("${checked.count { it }} of ${GuideContent.STEPS.size} done", style = MaterialTheme.typography.titleMedium)
            GuideContent.STEPS.forEachIndexed { i, step ->
                val isChecked = checked.getOrElse(i) { false }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .toggleable(value = isChecked, role = Role.Checkbox, onValueChange = { onToggle(i) })
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = isChecked, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text(step)
                }
            }
            Text("Good to know", style = MaterialTheme.typography.titleMedium)
            GuideContent.INFO.forEach { (title, text) ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(text)
                    }
                }
            }
        }
    }
}
