package app.siddur.ui.calendar

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.siddur.core.day.DayInfo
import app.siddur.core.zmanim.SunriseKind
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.formatTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val weekdays = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
private val civil = DateTimeFormatter.ofPattern("d.M.yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(vm: CalendarViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsState()
    Scaffold(topBar = {
        TopAppBar(title = { Text("לוח שנה וזמנים") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } },
            actions = { TextButton(onClick = vm::toggleMode) { Text(if (st?.mode == CalendarMode.GREGORIAN) "חודש עברי" else "חודש לועזי") } })
    }) { pad ->
        val s = st ?: return@Scaffold
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.move(-1) }) { Text("הקודם") }
                Text(s.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                TextButton(onClick = { vm.move(1) }) { Text("הבא") }
            }
            MonthGrid(s, vm::select)
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            DayDetails(s.selected, s)
        }
    }
}

@Composable
private fun MonthGrid(s: CalendarState, onSelect: (java.time.LocalDate) -> Unit) {
    Row(Modifier.fillMaxWidth()) { weekdays.forEach { Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    val lead = s.days.first().date.dayOfWeek.value % 7 // Sunday = 0
    val cells: List<DayInfo?> = List(lead) { null } + s.days
    cells.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val d = week.getOrNull(i)
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) { if (d != null) DayCell(d, s, onSelect) }
            }
        }
    }
}

@Composable
private fun DayCell(d: DayInfo, s: CalendarState, onSelect: (java.time.LocalDate) -> Unit) {
    val selected = d.date == s.selected.date
    val shape = RoundedCornerShape(8.dp)
    var m = Modifier.fillMaxWidth().aspectRatio(1f).testTag("calendar_day_${d.date}")
    m = if (selected) m.background(MaterialTheme.colorScheme.primaryContainer, shape) else m
    m = if (d.date == s.today) m.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else m
    Column(m.clickable { onSelect(d.date) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val (big, small) = if (s.mode == CalendarMode.HEBREW) d.hebrewDay to "${d.date.dayOfMonth}" else "${d.date.dayOfMonth}" to d.hebrewDay
        Text(big, fontSize = 17.sp, fontWeight = if (d.events.isNotEmpty()) FontWeight.Bold else FontWeight.Normal)
        Text(small, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (d.events.isNotEmpty()) Box(Modifier.padding(top = 1.dp).background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(50)).padding(2.dp))
    }
}

@Composable
private fun DayDetails(d: DayInfo, s: CalendarState) {
    Text(d.hebrew, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    Text(d.date.format(civil), color = MaterialTheme.colorScheme.onSurfaceVariant)
    d.events.forEach { Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium) }
    d.parsha?.let { Text((if (d.date.dayOfWeek.value == 6) "" else "פרשת השבוע: ") + it, style = MaterialTheme.typography.bodyLarge) }
    Spacer(Modifier.padding(top = 8.dp))
    val zone = ZoneId.of(s.settings.place.timeZoneId)
    Text("זמנים ב${s.settings.place.name}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
    d.times.forEach { (zman, t) ->
        val label = zman.hebrew + if (zman == Zman.SUNRISE && s.settings.zmanim.sunrise == SunriseKind.VISIBLE) " (קירוב)" else ""
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Text(label, Modifier.weight(1f))
            Text(formatTime(t, zone, s.settings.zmanim, zman.rounding), fontWeight = FontWeight.Medium)
        }
    }
    Spacer(Modifier.padding(bottom = 24.dp))
}
