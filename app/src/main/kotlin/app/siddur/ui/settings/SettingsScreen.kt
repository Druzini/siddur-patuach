package app.siddur.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.DateChange
import app.siddur.core.settings.LevanaEnd
import app.siddur.core.settings.NightMode
import app.siddur.core.settings.PrayerFont
import app.siddur.core.settings.ReadingSettings
import app.siddur.core.settings.SilentMode
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.PurimDay
import app.siddur.core.settings.UserSettings
import app.siddur.data.SettingsRepository
import app.siddur.ui.hebrew
import app.siddur.ui.levanaFromHebrew
import app.siddur.ui.candleMinuteChoices
import app.siddur.core.zmanim.Alos
import app.siddur.core.zmanim.DayMethod
import app.siddur.core.zmanim.ShabbatEnd
import app.siddur.core.zmanim.SunriseKind
import app.siddur.core.zmanim.Tzeit
import app.siddur.core.zmanim.ZmanimSettings
import app.siddur.ui.lineSpacings
import app.siddur.ui.spacingHebrew
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(repo: SettingsRepository, onAbout: () -> Unit, onLocation: () -> Unit, onBack: () -> Unit) {
    val s by repo.settings.collectAsState(initial = UserSettings())
    val c by repo.customs.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    fun set(f: (UserSettings) -> UserSettings) = scope.launch { repo.update(f) }
    fun setC(f: (CustomsProfile) -> CustomsProfile) = scope.launch { repo.updateCustoms(f) }

    Scaffold(topBar = { TopAppBar(title = { Text("הגדרות") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } }) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Header("הסידור")
            Toggle("אני אשה", "נוסח הברכות לאשה", s.woman) { v -> set { it.copy(woman = v) } }
            Choice("מצב תפילה", PrayerMode.entries, s.mode, { it.hebrew }) { v -> set { it.copy(mode = v) } }
            Toggle("מוריד הטל", "לומר \"מוריד הטל\" בימות הקיץ", s.showMoridHatal) { v -> set { it.copy(showMoridHatal = v) } }
            TextSetting("פסוק אישי", "נאמר לפני \"יהיו לרצון\" בסוף העמידה", s.personalVerse) { v -> set { it.copy(personalVerse = v) } }
            TextSetting("תפילה לחולה", "שם החולה, למשל: משה בן שרה", s.sickName) { v -> set { it.copy(sickName = v) } }
            Choice("פורים", PurimDay.entries, s.purimDay, { it.hebrew }) { v -> set { it.copy(purimDay = v) } }
            Toggle("חגים לאומיים", "תפילות מיוחדות ליום העצמאות וליום ירושלים", s.nationalHolidays) { v -> set { it.copy(nationalHolidays = v) } }
            Toggle("נחם", "לומר \"נחם\" בכל התפילות", s.nachemAlways) { v -> set { it.copy(nachemAlways = v) } }
            Toggle("אני בישראל", "מנהגי ארץ ישראל", s.inIsrael) { v -> set { it.copy(inIsrael = v) } }
            Toggle("הערות הלכתיות", "להציג הערות כמו \"שכח ולא אמר…\"", s.showNotes) { v -> set { it.copy(showNotes = v) } }
            Choice("החלפת התאריך העברי", DateChange.entries, s.dateChange, { it.hebrew }) { v -> set { it.copy(dateChange = v) } }

            Header("זמנים ולוח שנה")
            Column(Modifier.fillMaxWidth().clickable(onClick = onLocation).padding(vertical = 10.dp)) {
                Text("מיקום", style = MaterialTheme.typography.bodyLarge)
                Text(s.place.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            val z = s.zmanim
            fun setZ(f: (ZmanimSettings) -> ZmanimSettings) = set { it.copy(zmanim = f(it.zmanim)) }
            Toggle("שעון 24 שעות", null, z.use24h) { v -> setZ { it.copy(use24h = v) } }
            Choice("הדלקת נרות", candleMinuteChoices, z.candleMinutes, { "$it דקות לפני השקיעה" }) { v -> setZ { it.copy(candleMinutes = v) } }
            Choice("צאת שבת", ShabbatEnd.entries, z.shabbatEnd, { it.hebrew }) { v -> setZ { it.copy(shabbatEnd = v) } }
            Choice("עלות השחר", Alos.entries, z.alos, { it.hebrew }) { v -> setZ { it.copy(alos = v) } }
            Choice("זריחה ושקיעה", SunriseKind.entries, z.sunrise, { it.hebrew }) { v -> setZ { it.copy(sunrise = v) } }
            Choice("זמני היום (ק״ש, תפילה, מנחה)", DayMethod.entries, z.day, { it.hebrew }) { v -> setZ { it.copy(day = v) } }
            Choice("צאת הכוכבים", Tzeit.entries, z.tzeit, { it.hebrew }) { v -> setZ { it.copy(tzeit = v) } }

            Header("תצוגה")
            val r = s.reading
            fun setR(f: (ReadingSettings) -> ReadingSettings) = set { it.copy(reading = f(it.reading)) }
            Choice("מצב לילה", NightMode.entries, r.nightMode, { it.hebrew }) { v -> setR { it.copy(nightMode = v) } }
            Toggle("הצגת כותרות", "כותרות הקטעים בתוך התפילה", r.showHeadings) { v -> setR { it.copy(showHeadings = v) } }
            Choice("ריווח שורות", lineSpacings, r.lineSpacing, { spacingHebrew(it) }) { v -> setR { it.copy(lineSpacing = v) } }
            Choice("גופן", PrayerFont.entries, r.font, { it.hebrew }) { v -> setR { it.copy(font = v) } }
            Toggle("מסך דלוק", "המסך לא נכבה בזמן תפילה", r.keepScreenOn) { v -> setR { it.copy(keepScreenOn = v) } }
            Toggle("נעילה למצב מאונך", null, r.portraitLock) { v -> setR { it.copy(portraitLock = v) } }

            Header("כללי")
            Choice("מצב שקט בזמן תפילה", SilentMode.entries, r.silentMode, { it.hebrew }) { v -> setR { it.copy(silentMode = v) } }

            c?.let { cp ->
                Header("מנהגי תחנון")
                Toggle("מאחרי יוה\"כ עד סוף תשרי", null, cp.tachanunEndOfTishrei) { v -> setC { it.copy(tachanunEndOfTishrei = v) } }
                Toggle("בשבוע שאחרי שבועות", null, cp.tachanunWeekAfterShavuos) { v -> setC { it.copy(tachanunWeekAfterShavuos = v) } }
                Toggle("י\"ג סיון בחו\"ל", null, cp.tachanun13SivanOutOfIsrael) { v -> setC { it.copy(tachanun13SivanOutOfIsrael = v) } }
                Toggle("פסח שני", null, cp.tachanunPesachSheni) { v -> setC { it.copy(tachanunPesachSheni = v) } }
                Toggle("ט\"ו אייר בחו\"ל", null, cp.tachanun15IyarOutOfIsrael) { v -> setC { it.copy(tachanun15IyarOutOfIsrael = v) } }
                Toggle("מנחה בערב ל\"ג בעומר", null, cp.tachanunMinchaErevLagBaomer) { v -> setC { it.copy(tachanunMinchaErevLagBaomer = v) } }
                Toggle("שבעת ימי המילואים", null, cp.tachanunShivasYemeiHamiluim) { v -> setC { it.copy(tachanunShivasYemeiHamiluim = v) } }
                Toggle("שבוע \"הוד שבהוד\"", null, cp.tachanunWeekOfHod) { v -> setC { it.copy(tachanunWeekOfHod = v) } }
                Toggle("שבוע פורים", null, cp.tachanunWeekOfPurim) { v -> setC { it.copy(tachanunWeekOfPurim = v) } }
                Toggle("יום שישי", null, cp.tachanunFridays) { v -> setC { it.copy(tachanunFridays = v) } }
                Toggle("יום ראשון", null, cp.tachanunSundays) { v -> setC { it.copy(tachanunSundays = v) } }
                Toggle("במנחה כל השנה", null, cp.tachanunMinchaAllYear) { v -> setC { it.copy(tachanunMinchaAllYear = v) } }
                Toggle("הלל בחגים לאומיים", null, cp.hallelOnNationalHolidays) { v -> setC { it.copy(hallelOnNationalHolidays = v) } }

                Header("מנהגי קידוש לבנה")
                Choice("מתחילים לקדש", CustomsProfile.LEVANA_FROM_DAYS, cp.kiddushLevanaFromDays, { levanaFromHebrew(it) }) { v -> setC { it.copy(kiddushLevanaFromDays = v) } }
                Choice("אפשר לקדש עד", LevanaEnd.entries, cp.kiddushLevanaUntil, { it.hebrew }) { v -> setC { it.copy(kiddushLevanaUntil = v) } }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("אודות ורישיונות", Modifier.fillMaxWidth().clickable(onClick = onAbout).padding(vertical = 14.dp), color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
}

@Composable
private fun Toggle(title: String, subtitle: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, value: T, label: (T) -> String, onChange: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(label(value), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { open = false }) { Text("סגור") } },
        title = { Text(title) },
        text = {
            Column {
                options.forEach { o ->
                    Row(Modifier.fillMaxWidth().clickable { onChange(o); open = false }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = o == value, onClick = { onChange(o); open = false })
                        Text(label(o))
                    }
                }
            }
        },
    )
}

@Composable
private fun TextSetting(title: String, hint: String, value: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var draft by remember(value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(value.ifBlank { hint }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { onChange(draft.trim()); open = false }) { Text("שמור") } },
        dismissButton = { TextButton(onClick = { open = false }) { Text("ביטול") } },
        title = { Text(title) },
        text = { OutlinedTextField(draft, { draft = it }, placeholder = { Text(hint) }) },
    )
}
