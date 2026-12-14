package app.siddur.ui.prayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.siddur.core.content.Kind
import app.siddur.core.day.Fact
import app.siddur.core.content.Shown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import app.siddur.MainActivity
import kotlinx.coroutines.flow.drop
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.ReadingSettings
import app.siddur.core.settings.clampScale
import app.siddur.ui.theme.family
import app.siddur.ui.hebrew
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(vm: PrayerViewModel, onBack: () -> Unit) {
    val shown by vm.shown.collectAsState()
    val overrides by vm.overrides.collectAsState()
    val mode by vm.mode.collectAsState()
    val choices by vm.choices.collectAsState()
    val needsFood by vm.needsFoodChoice.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sections = shown.withIndex().filter { it.value is Shown.Section }
    val current = sections.lastOrNull { it.index <= listState.firstVisibleItemIndex }?.value as? Shown.Section
    var sectionsOpen by remember { mutableStateOf(false) }
    var optionsOpen by remember { mutableStateOf(false) }
    var displayOpen by remember { mutableStateOf(false) }
    val reading by vm.reading.collectAsState()
    val scroller = remember { AutoScroller(vm.reading.value.scrollSpeed) }
    val activity = LocalContext.current as? MainActivity
    DisposableEffect(scroller) {
        activity?.volumeHandler = { up -> scroller.onVolumeKey(up) }
        onDispose { activity?.volumeHandler = null }
    }
    // Settings load after the screen is built: take the saved speed when it arrives, save only real changes.
    LaunchedEffect(reading.scrollSpeed) { scroller.setSpeed(reading.scrollSpeed) }
    LaunchedEffect(scroller) {
        scroller.speed.collect { v -> if (v != vm.reading.value.scrollSpeed) vm.setReading { it.copy(scrollSpeed = v) } }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Box {
                    Text(current?.title ?: vm.title.ifEmpty { vm.service.hebrew }, Modifier.clickable { sectionsOpen = true }, maxLines = 1)
                    DropdownMenu(expanded = sectionsOpen, onDismissRequest = { sectionsOpen = false }) {
                        sections.forEach { (i, s) ->
                            DropdownMenuItem(text = { Text((s as Shown.Section).title) }, onClick = {
                                sectionsOpen = false
                                scope.launch { listState.scrollToItem(i) }
                            })
                        }
                    }
                }
            },
            navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } },
            actions = {
                TextButton(onClick = { displayOpen = true }) { Text("תצוגה") }
                Box {
                    TextButton(onClick = { optionsOpen = true }) { Text("אפשרויות") }
                    DropdownMenu(expanded = optionsOpen, onDismissRequest = { optionsOpen = false }) {
                        Text("מצב תפילה", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.labelMedium)
                        PrayerMode.entries.forEach { m ->
                            DropdownMenuItem(text = { Text(m.hebrew) }, leadingIcon = { RadioButton(selected = m == mode, onClick = null) }, onClick = { vm.setMode(m) })
                        }
                        HorizontalDivider()
                        vm.choiceLabels.forEach { (fact, label) ->
                            DropdownMenuItem(text = { Text(label) }, enabled = fact != Fact.ZIMUN_ASARA || Fact.ZIMUN in choices,
                                leadingIcon = { Checkbox(fact in choices, null) }, onClick = { vm.toggleChoice(fact) })
                        }
                        if (vm.choiceLabels.isNotEmpty()) HorizontalDivider()
                        DropdownMenuItem(text = { Text("בית אבל") }, leadingIcon = { Checkbox(overrides.beitAvel, null) },
                            onClick = { vm.setOverrides(overrides.copy(beitAvel = !overrides.beitAvel)) })
                        DropdownMenuItem(text = { Text("ללא תחנון") }, leadingIcon = { Checkbox(overrides.noTachanun, null) },
                            onClick = { vm.setOverrides(overrides.copy(noTachanun = !overrides.noTachanun)) })
                    }
                }
            },
        )
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (needsFood) Text("בחר מה אכלת בתפריט האפשרויות", Modifier.fillMaxWidth().padding(16.dp),
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AutoScrollingPrayer(shown, reading, listState, scroller, onScale = { v -> vm.setReading { it.copy(textScale = v) } })
            }
        }
        PrayerSession(reading)
        if (displayOpen) DisplayPanel(reading, onChange = vm::setReading, onDismiss = { displayOpen = false })
    }
}

const val PRAYER_LIST = "prayer_list"

/** Two-finger pinch changes the text size; one finger still scrolls the list. */
private fun Modifier.pinchToScale(current: () -> Float, onLive: (Float) -> Unit, onEnd: (Float) -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var scale = current()
        var changed = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val zoom = event.calculateZoom()
                if (zoom != 1f) {
                    scale = clampScale(scale * zoom); changed = true
                    onLive(scale)
                    event.changes.forEach { it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
        if (changed) onEnd(scale)
    }
}

/** The prayer itself: section titles, headings, instructions and text, styled by the reading settings. */
@Composable
fun PrayerText(
    shown: List<Shown>,
    reading: ReadingSettings,
    listState: LazyListState = rememberLazyListState(),
    onScale: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var scale by remember(reading.textScale) { mutableFloatStateOf(reading.textScale) }
    val family = reading.font.family()
    val base = 22f * scale
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier.fillMaxSize().testTag(PRAYER_LIST).pinchToScale({ scale }, { scale = it }, onScale),
    ) {
        itemsIndexed(shown, key = { i, item -> if (item is Shown.Text) item.id + "#" + i else "s#$i" }) { _, item ->
            when (item) {
                // Hidden headings stay in the list as empty anchors, so section jumps keep their indices.
                is Shown.Section -> if (reading.showHeadings) Text(
                    item.title, Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 8.dp),
                    fontSize = (base * 0.95f).sp, fontFamily = family, color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
                ) else Spacer(Modifier.height(0.dp))
                // App-written notes (text missing from the sources) look unlike liturgy: small, muted, not bold.
                is Shown.Text -> if (item.note) Text(item.text, Modifier.padding(vertical = 4.dp), fontSize = (base * 0.68f).sp,
                    lineHeight = (base * 0.68f * reading.lineSpacing).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else when (item.kind) {
                    Kind.HEADING -> Text(item.text, Modifier.padding(top = 14.dp, bottom = 4.dp), fontFamily = family,
                        fontSize = (base * 0.9f).sp, lineHeight = (base * 0.9f * reading.lineSpacing).sp, fontWeight = FontWeight.Bold)
                    Kind.INSTRUCTION -> Text(item.text, Modifier.padding(vertical = 4.dp), fontSize = (base * 0.68f).sp,
                        lineHeight = (base * 0.68f * reading.lineSpacing).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Kind.TEXT -> Text(item.text, Modifier.padding(vertical = 4.dp), fontFamily = family,
                        fontSize = base.sp, lineHeight = (base * reading.lineSpacing).sp)
                }
            }
        }
    }
}
