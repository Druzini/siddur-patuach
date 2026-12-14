package app.siddur.ui.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.siddur.core.settings.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val LOCATION_SEARCH = "location_search"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationScreen(vm: LocationViewModel, current: UserSettings?, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val query by vm.query.collectAsState()
    val message by vm.message.collectAsState()
    var busy by remember { mutableStateOf(false) }
    // Navigation must run on the main thread; the save may resume elsewhere.
    fun gps() = scope.launch(Dispatchers.Main.immediate) { busy = true; val ok = vm.useGps(); busy = false; if (ok) onBack() }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { gps() }

    Scaffold(topBar = { TopAppBar(title = { Text("מיקום") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } }) }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            current?.let { Text("עכשיו: ${it.place.name}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp)) }
            OutlinedButton(onClick = { ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
                enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("המיקום שלי (GPS)") }
            Text("המיקום נשאר בטלפון ולא נשלח לשום מקום.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            message?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            OutlinedTextField(query, { vm.query.value = it }, label = { Text("חיפוש עיר") }, singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag(LOCATION_SEARCH))
            // Computed from the collected query so typing redraws the list (vm.query.value alone is not tracked by Compose).
            val results = remember(query) { vm.results() }
            LazyColumn {
                items(results) { p ->
                    Column(Modifier.fillMaxWidth().clickable { scope.launch(Dispatchers.Main.immediate) { vm.choose(p); onBack() } }.padding(vertical = 12.dp)) {
                        Text(p.name, style = MaterialTheme.typography.bodyLarge)
                        Text(p.timeZoneId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
