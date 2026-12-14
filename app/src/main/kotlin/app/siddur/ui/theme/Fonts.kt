package app.siddur.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.siddur.R
import app.siddur.core.settings.PrayerFont

private val frankRuhl = FontFamily(Font(R.font.frank_ruhl_libre))
private val david = FontFamily(Font(R.font.david_libre_regular), Font(R.font.david_libre_bold, FontWeight.Bold))
private val notoSerif = FontFamily(Font(R.font.noto_serif_hebrew))

fun PrayerFont.family(): FontFamily = when (this) {
    PrayerFont.FRANK_RUHL -> frankRuhl
    PrayerFont.DAVID -> david
    PrayerFont.NOTO_SERIF -> notoSerif
}
