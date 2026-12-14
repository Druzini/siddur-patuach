package app.siddur.ui.prayer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.siddur.core.settings.NightMode
import app.siddur.core.settings.PrayerFont
import app.siddur.core.settings.ReadingSettings
import app.siddur.ui.hebrew
import app.siddur.ui.lineSpacings
import app.siddur.ui.spacingHebrew
import app.siddur.ui.theme.family

/** Display options from inside a prayer: night mode, headings, spacing, font. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisplayPanel(r: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Label("מצב לילה")
            Chips(NightMode.entries, r.nightMode, { Text(it.hebrew) }) { v -> onChange { it.copy(nightMode = v) } }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("הצגת כותרות", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(r.showHeadings, { v -> onChange { it.copy(showHeadings = v) } })
            }
            Label("ריווח שורות")
            Chips(lineSpacings, r.lineSpacing, { Text(spacingHebrew(it)) }) { v -> onChange { it.copy(lineSpacing = v) } }
            Label("גופן")
            Chips(PrayerFont.entries, r.font, { Text(it.hebrew, fontFamily = it.family()) }) { v -> onChange { it.copy(font = v) } }
        }
    }
}

@Composable
private fun Label(text: String) = Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

@Composable
private fun <T> Chips(options: List<T>, value: T, label: @Composable (T) -> Unit, onPick: (T) -> Unit) {
    Row {
        options.forEach { o -> FilterChip(selected = o == value, onClick = { onPick(o) }, label = { label(o) }, modifier = Modifier.padding(end = 8.dp)) }
    }
}
