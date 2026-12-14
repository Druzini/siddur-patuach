package app.siddur

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import android.content.pm.ActivityInfo
import androidx.compose.runtime.getValue
import app.siddur.core.settings.NightMode
import kotlinx.coroutines.flow.map
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.siddur.core.day.Service
import app.siddur.ui.about.AboutScreen
import app.siddur.ui.about.LicenseScreen
import app.siddur.core.content.PrayerGroup
import app.siddur.ui.home.BlessingsScreen
import app.siddur.ui.home.HomeScreen
import app.siddur.ui.home.HomeViewModel
import app.siddur.ui.prayer.PrayerScreen
import app.siddur.ui.prayer.PrayerViewModel
import app.siddur.ui.settings.SettingsScreen
import app.siddur.ui.theme.SiddurTheme
import app.siddur.ui.location.LocationScreen
import app.siddur.ui.calendar.CalendarScreen
import app.siddur.ui.reminders.RemindersScreen
import app.siddur.ui.calendar.CalendarViewModel
import app.siddur.ui.location.LocationViewModel
import app.siddur.device.AndroidPhoneLocation
import com.kosherjava.zmanim.hebrewcalendar.JewishDate

@Composable
fun SiddurApp() {
    val container = AppContainer.get(LocalContext.current)
    val nav = rememberNavController()
    val night by container.settings.settings.map { it.reading.nightMode }.collectAsState(initial = NightMode.SYSTEM)
    val portrait by container.settings.settings.map { it.reading.portraitLock }.collectAsState(initial = false)
    val activity = LocalContext.current as? android.app.Activity
    LaunchedEffect(portrait) {
        activity?.requestedOrientation = if (portrait) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    SiddurTheme(night) {
        Surface {
            NavHost(nav, startDestination = "home") {
                composable("home") {
                    val vm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container) } })
                    HomeScreen(vm,
                        onPrayer = { id, d, s -> nav.navigate("prayer/$id/${d.jewishYear}/${d.jewishMonth}/${d.jewishDayOfMonth}/${s.name}") },
                        onMoreBlessings = { d, s -> nav.navigate("blessings/${d.jewishYear}/${d.jewishMonth}/${d.jewishDayOfMonth}/${s.name}") },
                        onSettings = { nav.navigate("settings") },
                        onLocation = { nav.navigate("location") },
                        onCalendar = { nav.navigate("calendar") },
                        onReminders = { nav.navigate("reminders") })
                }
                composable("blessings/{y}/{m}/{d}/{service}") { e ->
                    val a = requireNotNull(e.arguments)
                    val entries = container.content.catalog.filter { it.group == PrayerGroup.MORE_BLESSINGS }
                    BlessingsScreen(entries, onOpen = { id -> nav.navigate("prayer/$id/${a.getString("y")}/${a.getString("m")}/${a.getString("d")}/${a.getString("service")}") }, onBack = { nav.popBackStack() })
                }
                composable("prayer/{id}/{y}/{m}/{d}/{service}") { e ->
                    val a = requireNotNull(e.arguments)
                    val id = requireNotNull(a.getString("id"))
                    val service = Service.valueOf(requireNotNull(a.getString("service")))
                    val date = JewishDate(a.getString("y")!!.toInt(), a.getString("m")!!.toInt(), a.getString("d")!!.toInt())
                    val vm: PrayerViewModel = viewModel(factory = viewModelFactory { initializer { PrayerViewModel(container, id, date, service) } })
                    PrayerScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("settings") {
                    SettingsScreen(container.settings, onAbout = { nav.navigate("about") }, onLocation = { nav.navigate("location") }, onBack = { nav.popBackStack() })
                }
                composable("reminders") { RemindersScreen(container.settings, onBack = { nav.popBackStack() }) }
                composable("calendar") {
                    val vm: CalendarViewModel = viewModel(factory = viewModelFactory { initializer { CalendarViewModel(container.settings) } })
                    CalendarScreen(vm, onBack = { nav.popBackStack() })
                }
                composable("location") {
                    val vm: LocationViewModel = viewModel(factory = viewModelFactory {
                        initializer { LocationViewModel(container.cities, AndroidPhoneLocation(container.appContext), container.settings) }
                    })
                    val current by container.settings.settings.collectAsState(initial = null)
                    LocationScreen(vm, current, onBack = { nav.popBackStack() })
                }
                composable("about") { AboutScreen(container.content.sources, onLicense = { nav.navigate("license/$it") }, onBack = { nav.popBackStack() }) }
                composable("license/{file}") { e -> LicenseScreen(requireNotNull(e.arguments?.getString("file")), onBack = { nav.popBackStack() }) }
            }
        }
    }
}
