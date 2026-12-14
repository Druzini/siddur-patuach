package app.siddur.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.siddur.core.day.Service
import app.siddur.ui.hebrew
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.util.Calendar

@Composable
fun HomeScreen(vm: HomeViewModel, onPrayer: (String, JewishDate, Service) -> Unit, onMoreBlessings: (JewishDate, Service) -> Unit, onSettings: () -> Unit, onLocation: () -> Unit, onCalendar: () -> Unit, onReminders: () -> Unit) {
    val st by vm.state.collectAsState()
    val s = st ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(40.dp))
        Text(s.dateText, fontSize = 30.sp, color = MaterialTheme.colorScheme.primary)
        Text(s.dayText, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        s.events.forEach { Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 4.dp)) }
        TextButton(onClick = onLocation) { Text("מיקום: ${s.place}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.height(20.dp))
        if (s.special.isNotEmpty()) {
            SectionTitle("מועדים מיוחדים")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                s.special.forEach { (e, note) ->
                    Button(onClick = { onPrayer(e.id, s.date, s.current) }, Modifier.fillMaxWidth().height(56.dp)) {
                        Text(if (note == null) e.title else "${e.title} · $note", fontSize = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        SectionTitle("תפילות יומיות")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Service.entries.forEach { service ->
                // Maariv belongs to the evening that begins the next Hebrew day; earlier prayers to the current day.
                val date = when {
                    s.current == Service.MAARIV && service != Service.MAARIV -> (s.date.clone() as JewishDate).apply { back() }
                    s.current != Service.MAARIV && service == Service.MAARIV -> (s.date.clone() as JewishDate).apply { forward(Calendar.DATE, 1) }
                    else -> s.date
                }
                val label = service.hebrew + if (service == s.current) " · עכשיו" else ""
                if (service == s.current) Button(onClick = { onPrayer(service.name.lowercase(), date, service) }, Modifier.fillMaxWidth().height(56.dp)) { Text(label, fontSize = 20.sp) }
                else OutlinedButton(onClick = { onPrayer(service.name.lowercase(), date, service) }, Modifier.fillMaxWidth().height(56.dp)) { Text(label, fontSize = 20.sp) }
            }
            s.daily.forEach { e -> OutlinedButton(onClick = { onPrayer(e.id, s.date, s.current) }, Modifier.fillMaxWidth().height(48.dp)) { Text(e.title) } }
        }
        Spacer(Modifier.height(20.dp))
        SectionTitle("ברכות")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            s.blessings.forEach { e -> OutlinedButton(onClick = { onPrayer(e.id, s.date, s.current) }, Modifier.fillMaxWidth().height(48.dp)) { Text(e.title) } }
            OutlinedButton(onClick = { onMoreBlessings(s.date, s.current) }, Modifier.fillMaxWidth().height(48.dp)) { Text("ברכות נוספות") }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedButton(onClick = onCalendar, Modifier.fillMaxWidth().height(48.dp)) { Text("לוח שנה וזמנים") }
        OutlinedButton(onClick = onReminders, Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp)) { Text("תזכורות") }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onSettings) { Text("הגדרות") }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, Modifier.fillMaxWidth().padding(bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
