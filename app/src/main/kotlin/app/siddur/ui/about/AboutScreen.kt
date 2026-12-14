package app.siddur.ui.about

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.siddur.BuildConfig
import app.siddur.R
import app.siddur.core.content.Source

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(sources: List<Source>, onLicense: (String) -> Unit, onBack: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("אודות") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } }) }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text("גרסה ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            Text("סידור חינמי ופתוח בנוסח ספרד, בלי פרסומות ובלי מעקב.", style = MaterialTheme.typography.bodyLarge)
            Heading("פרטיות")
            Text("האפליקציה לא מתחברת לאינטרנט ולא אוספת שום מידע. המיקום, ההגדרות ושמות החולים נשמרים רק בטלפון.", style = MaterialTheme.typography.bodyMedium)
            Heading("מקורות הטקסט")
            sourceCredits(sources).forEach { (name, link) ->
                Text(name, style = MaterialTheme.typography.bodyMedium)
                Text(link, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
            }
            Text("הטקסטים חולקו לקטעים ומוצגים לפי היום. מה שמקורו בתורת אמת (CC-BY-NC) מותר לשימוש לא מסחרי בלבד, ולכן האפליקציה חינמית לתמיד.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("רשימת הערים: GeoNames – CC BY 4.0 (geonames.org)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            Heading("ספריות וגופנים")
            Text("לחיצה פותחת את הרישיון המלא.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            components.forEach { c ->
                Text("${c.name} – ${c.license}", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().clickable { onLicense(c.file) }.padding(vertical = 12.dp))
            }
        }
    }
}

@Composable
private fun Heading(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))

/** One entry per text source: its name with the licence, and its link. Tikkun Chatzot's source is named in Hebrew. */
internal fun sourceCredits(sources: List<Source>): List<Pair<String, String>> = sources.map { s ->
    val name = if (s.title == "Shaliehsaboo Edition") "תיקון חצות: סידור עדות המזרח, מהדורת Shaliehsaboo" else s.title
    "$name – ${s.license}" to "דרך ספריא: ${s.url}"
}
