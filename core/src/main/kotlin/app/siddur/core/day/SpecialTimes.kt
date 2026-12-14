package app.siddur.core.day

import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.LevanaEnd
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.ZmanimCalculator
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.Instant
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** A prayer or ceremony that belongs to this moment only; [note] is a short line such as the candle number. */
data class Special(val id: String, val note: String? = null)

/** What is special now: shown only at its time, never on Shabbat or Yom Tov itself (a phone is not used then). */
object SpecialTimes {
    fun at(now: Instant, s: UserSettings, c: CustomsProfile): List<Special> {
        if (insideHolyTime(now, s)) return emptyList()
        val (date, service) = EffectiveDate.at(now, s)
        val facts = DayFactsCalculator(c).facts(date, service, s)
        val jc = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).apply { inIsrael = s.inIsrael }
        val holy = jc.isAssurBemelacha
        val out = mutableListOf<Special>()

        // On Friday the Mincha service starts at midday, but candles lit before plag haMincha are not valid: show the card from plag.
        ChanukahNight.candle(date, service)?.takeIf { service != Service.MINCHA || fromPlag(now, s) }
            ?.let { out += Special("chanukah_lighting", "נר $it") }

        if (service == Service.MAARIV && jc.dayOfOmer in 1..49 && !holy) {
            out += Special("sefirat_haomer", "היום ${jc.dayOfOmer} לעומר")
        }

        // The flame/spice facts cover Saturday night (also the one that begins a postponed fast) and the night after Yom Kippur.
        if (service == Service.MAARIV && !holy &&
            (Fact.HAVDALA_NER in facts || Fact.HAVDALA_BESAMIM in facts || Fact.MOTZAEI_YOM_TOV in facts ||
                endsPostponedTishaBav(jc, s))) {
            out += Special("havdala")
        }

        if (kiddushLevana(now, jc, holy, s, c)) out += Special("kiddush_levana")

        val ilanotMonth = if (s.place.latitude >= 0) JewishDate.NISSAN
        else JewishDate.TISHREI
        if (jc.jewishMonth == ilanotMonth && !holy) out += Special("birkat_hailanot")

        if (service == Service.MINCHA && jc.dayOfWeek == Calendar.FRIDAY && !holy) out += Special("shir_hashirim")

        if (service != Service.MAARIV &&
            (Fact.ASARA_BETEVET in facts || Fact.TAANIT_ESTHER in facts || Fact.SHIVA_ASAR_BETAMMUZ in facts)) {
            out += Special("selichot")
        }
        return out
    }

    /**
     * Whether the user's own Shabbat/Yom Tov is on: from candle-lighting before it until the user's end-of-Shabbat time.
     * Nothing is shown then, whatever the date change says.
     */
    private fun insideHolyTime(now: Instant, s: UserSettings): Boolean {
        val local = now.atZone(TimeZone.getTimeZone(s.place.timeZoneId).toZoneId()).toLocalDate()
        val civil = JewishCalendar(local).apply { inIsrael = s.inIsrael }
        return when {
            civil.isAssurBemelacha ->
                civil.isTomorrowShabbosOrYomTov ||
                    ZmanimCalculator.shabbatEnd(local, s.place, s.zmanim)?.let { now.isBefore(it) } ?: false
            civil.isTomorrowShabbosOrYomTov ->
                ZmanimCalculator.candleLighting(local, s.place, s.zmanim)?.let { !now.isBefore(it) } ?: false
            else -> false
        }
    }

    /** Whether plag haMincha of the civil day of [now] has passed (false when plag cannot be computed). */
    private fun fromPlag(now: Instant, s: UserSettings): Boolean {
        val local = now.atZone(TimeZone.getTimeZone(s.place.timeZoneId).toZoneId()).toLocalDate()
        val plag = ZmanimCalculator.day(local, s.place, s.zmanim, s.inIsrael)[Zman.PLAG] ?: return false
        return !now.isBefore(plag)
    }

    /** The night after a 9 Av that was postponed to Sunday: havdala is said, but without flame or spices. */
    private fun endsPostponedTishaBav(today: JewishCalendar, s: UserSettings): Boolean {
        val yesterday = (today.clone() as JewishCalendar).apply { back() }
        yesterday.inIsrael = s.inIsrael
        return yesterday.isTishaBav && yesterday.dayOfWeek == Calendar.SUNDAY
    }

    /** At night (nightfall until dawn) inside the window after the molad, not on Shabbat/Yom Tov nights, not before 10 Av or 11 Tishrei. */
    private fun kiddushLevana(now: Instant, jc: JewishCalendar, holy: Boolean, s: UserSettings, c: CustomsProfile): Boolean {
        if (holy) return false
        val month = jc.jewishMonth
        // In Av: not until the night after the fast (10 Av, or 11 Av when the fast was postponed to Sunday).
        if (month == JewishDate.AV && (jc.jewishDayOfMonth < 10 || jc.isTishaBav)) return false
        if (month == JewishDate.TISHREI && jc.jewishDayOfMonth < 11) return false

        val tz = TimeZone.getTimeZone(s.place.timeZoneId)
        val z = ZmanimCalculator.calendar(now.atZone(tz.toZoneId()).toLocalDate(), s.place)
        val at = Date.from(now)
        val tzeit = ZmanimCalculator.tzeit(z, s.zmanim)
        val alos = ZmanimCalculator.alos(z, s.zmanim)
        val night = tzeit != null && !at.before(tzeit) || alos != null && at.before(alos)
        if (!night) return false

        // The molad-based times of the night's Hebrew month. ComplexZmanimCalendar's variants return a value only on the one civil
        // day when the time falls (null on every other day), which cannot answer "are we inside the window"; null is still "not in it".
        val from = (if (c.kiddushLevanaFromDays <= 3) jc.tchilasZmanKidushLevana3Days else jc.tchilasZmanKidushLevana7Days) ?: return false
        val until = (if (c.kiddushLevanaUntil == LevanaEnd.HALF_MONTH) jc.sofZmanKidushLevanaBetweenMoldos else jc.sofZmanKidushLevana15Days) ?: return false
        return !at.before(from) && at.before(until)
    }
}
