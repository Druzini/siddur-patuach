package app.siddur.ui.about

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** A bundled library or font; [file] is its full licence text in assets/licenses. */
internal data class Component(val name: String, val license: String, val file: String)

internal val components = listOf(
    Component("KosherJava Zmanim", "LGPL 2.1", "LGPL-2.1.txt"),
    Component("AndroidX, Jetpack Compose", "Apache 2.0", "Apache-2.0.txt"),
    Component("Kotlin, kotlinx", "Apache 2.0", "Apache-2.0.txt"),
    Component("Okio, Guava ListenableFuture, JSpecify", "Apache 2.0", "Apache-2.0.txt"),
    Component("Frank Ruhl Libre", "SIL OFL 1.1", "OFL-frank.txt"),
    Component("David Libre", "SIL OFL 1.1", "OFL-david.txt"),
    Component("Noto Serif Hebrew", "SIL OFL 1.1", "OFL-noto.txt"),
)

/** The licence itself, in English and left to right. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicenseScreen(file: String, onBack: () -> Unit) {
    val assets = LocalContext.current.assets
    val paragraphs = remember(file) { assets.open("licenses/$file").bufferedReader().use { it.readText() }.split(Regex("\n\\s*\n")) }
    Scaffold(topBar = { TopAppBar(title = { Text("רישיון") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } }) }) { pad ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp)) {
                items(paragraphs) { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 6.dp)) }
            }
        }
    }
}
