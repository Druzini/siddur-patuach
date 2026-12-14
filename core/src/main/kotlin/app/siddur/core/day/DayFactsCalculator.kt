package app.siddur.core.day

import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.DayOverrides
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.PurimDay
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.util.Calendar

/** The facts that decide which text is said, for one Hebrew date and prayer. */
class DayFactsCalculator(private val customs: CustomsProfile) {
    private val rules = customs.toTefilaRules()

    fun facts(date: JewishDate, service: Service, s: UserSettings, o: DayOverrides = DayOverrides()): Set<Fact> {
        val jc = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).apply {
            inIsrael = s.inIsrael
            isUseModernHolidays = true
            isMukafChoma = s.purimDay == PurimDay.FIFTEEN
        }
        val f = mutableSetOf(service.fact)
        fun add(fact: Fact, on: Boolean) { if (on) f += fact }

        when (jc.dayOfWeek) {
            Calendar.SUNDAY -> f += Fact.SUNDAY
            Calendar.MONDAY -> f += Fact.MONDAY
            Calendar.TUESDAY -> f += Fact.TUESDAY
            Calendar.WEDNESDAY -> f += Fact.WEDNESDAY
            Calendar.THURSDAY -> f += Fact.THURSDAY
            Calendar.FRIDAY -> f += Fact.FRIDAY
            Calendar.SATURDAY -> f += Fact.SHABBAT
        }
        add(Fact.MONDAY_THURSDAY, jc.dayOfWeek == Calendar.MONDAY || jc.dayOfWeek == Calendar.THURSDAY)

        val index = jc.yomTovIndex
        val haatzmaut = index == JewishCalendar.YOM_HAATZMAUT
        val yerushalayim = index == JewishCalendar.YOM_YERUSHALAYIM
        val nationalDay = haatzmaut || yerushalayim
        add(Fact.ROSH_CHODESH, jc.isRoshChodesh)
        add(Fact.CHANUKAH, jc.isChanukah)
        add(Fact.PURIM, jc.isPurim)
        add(Fact.PURIM_KATAN, index == JewishCalendar.PURIM_KATAN && s.purimDay == PurimDay.FOURTEEN ||
            index == JewishCalendar.SHUSHAN_PURIM_KATAN && s.purimDay == PurimDay.FIFTEEN)
        val taanit = jc.isTaanis && !jc.isYomKippur
        add(Fact.TAANIT_TZIBUR, taanit)
        add(Fact.TISHA_BAV, jc.isTishaBav)
        add(Fact.ASERET_YEMEI_TESHUVA, jc.isAseresYemeiTeshuva)
        add(Fact.CHOL_HAMOED, jc.isCholHamoed)
        add(Fact.PESACH, jc.isCholHamoedPesach || jc.isPesach)
        add(Fact.SUKKOT, jc.isCholHamoedSuccos || jc.isSuccos)
        add(Fact.OMER, jc.dayOfOmer > 0)
        add(Fact.YAALEH_VEYAVO, rules.isYaalehVeyavoRecited(jc))
        add(Fact.AL_HANISSIM, rules.isAlHanissimRecited(jc))
        val hallelAllowed = !nationalDay || (s.nationalHolidays && customs.hallelOnNationalHolidays)
        add(Fact.HALLEL, rules.isHallelRecited(jc) && hallelAllowed)
        add(Fact.HALLEL_SHALEM, rules.isHallelShalemRecited(jc) && hallelAllowed)
        add(Fact.MASHIV_HARUACH, rules.isMashivHaruachRecited(jc))
        add(Fact.MORID_HATAL, rules.isMoridHatalRecited(jc) && s.showMoridHatal)
        add(Fact.VTEN_TAL_UMATAR, rules.isVeseinTalUmatarRecited(jc))
        add(Fact.VTEN_BERACHA, rules.isVeseinBerachaRecited(jc))
        val yesterday = (date.clone() as JewishDate).apply { back() }
        val yesterdayCal = JewishCalendar(yesterday.jewishYear, yesterday.jewishMonth, yesterday.jewishDayOfMonth).apply { inIsrael = s.inIsrael }
        add(Fact.ROSH_CHODESH_YESTERDAY, yesterdayCal.isRoshChodesh)
        add(Fact.MOTZAEI_YOM_TOV, service == Service.MAARIV && yesterdayCal.isYomTovAssurBemelacha && !jc.isAssurBemelacha)
        add(Fact.YOM_HAATZMAUT, haatzmaut)
        add(Fact.YOM_YERUSHALAYIM, yerushalayim)
        add(Fact.CHANUKAH_FIRST_NIGHT, ChanukahNight.candle(date, service) == 1)
        // Havdala at Maariv: a candle after Shabbat and Yom Kippur, spices only after Shabbat. On the Saturday night that
        // begins a postponed 9 Av the blessing on the flame is still said (Shulchan Aruch 556:1), without spices.
        // When the night itself begins Yom Tov (yaknehaz) there are no spices either.
        val afterShabbat = service == Service.MAARIV && yesterdayCal.dayOfWeek == Calendar.SATURDAY
        add(Fact.HAVDALA_NER, afterShabbat || service == Service.MAARIV && yesterdayCal.isYomKippur && !jc.isTishaBav)
        add(Fact.HAVDALA_BESAMIM, afterShabbat && !jc.isTishaBav && !jc.isAssurBemelacha)
        add(Fact.ASARA_BETEVET, index == JewishCalendar.TENTH_OF_TEVES)
        add(Fact.TAANIT_ESTHER, index == JewishCalendar.FAST_OF_ESTHER)
        add(Fact.SHIVA_ASAR_BETAMMUZ, index == JewishCalendar.SEVENTEEN_OF_TAMMUZ)

        // With modern holidays on, KosherJava drops Tachanun on Yom HaZikaron, Yom HaAtzmaut and Yom Yerushalayim
        // for everyone. Ask it about the plain calendar, and skip Tachanun only for users who keep the national days.
        val plain = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).apply {
            inIsrael = s.inIsrael
            isMukafChoma = s.purimDay == PurimDay.FIFTEEN
        }
        val tachanun = tachanunDay(index, jc, plain, s, o, service)
        add(Fact.TACHANUN, tachanun)
        add(Fact.TACHANUN_DAY, tachanunDay(index, jc, plain, s, o, Service.SHACHARIT))
        add(Fact.AVINU_MALKEINU, tachanun && (jc.isAseresYemeiTeshuva || (taanit && !jc.isTishaBav)))

        val erevPesach = jc.jewishMonth == JewishDate.NISSAN && jc.jewishDayOfMonth == 14
        val erevYomKippur = jc.jewishMonth == JewishDate.TISHREI && jc.jewishDayOfMonth == 9
        add(Fact.MIZMOR_LETODA, !jc.isCholHamoedPesach && !erevPesach && !erevYomKippur)
        add(Fact.LEDAVID, jc.jewishMonth == JewishDate.ELUL ||
            (jc.jewishMonth == JewishDate.TISHREI && jc.jewishDayOfMonth <= 21))

        if (service == Service.SHACHARIT && jc.isCholHamoed && jc.dayOfWeek != Calendar.SATURDAY) f += cholHamoedFacts(jc, s.inIsrael)

        add(Fact.WOMAN, s.woman)
        add(Fact.CHAZAN_MODE, s.mode == PrayerMode.CHAZAN)
        add(Fact.YACHID_MODE, s.mode == PrayerMode.YACHID)
        add(Fact.BEIT_AVEL, o.beitAvel)
        add(Fact.IN_ISRAEL, s.inIsrael)
        add(Fact.NATIONAL_HOLIDAYS, s.nationalHolidays)
        add(Fact.VAANEINU, s.vaaneinu)
        add(Fact.NACHEM, s.nachemAlways)
        add(Fact.SHOW_NOTES, s.showNotes)
        add(Fact.HAS_PERSONAL_VERSE, s.personalVerse.isNotBlank())
        add(Fact.HAS_SICK_NAME, s.sickName.isNotBlank())
        return f
    }

    /** Whether Tachanun is said on this date, for the given service (beit avel and "no Tachanun today" included). */
    private fun tachanunDay(index: Int, jc: JewishCalendar, plain: JewishCalendar, s: UserSettings, o: DayOverrides, service: Service): Boolean {
        val nationalDay = index == JewishCalendar.YOM_HAATZMAUT || index == JewishCalendar.YOM_YERUSHALAYIM
        val zikaron = index == JewishCalendar.YOM_HAZIKARON
        val day = when {
            service == Service.MAARIV -> false
            s.nationalHolidays && (nationalDay || (zikaron && service == Service.MINCHA)) -> false
            // KosherJava 2.5.0 treats Pesach Sheni as a no-Tachanun day even when the custom says otherwise.
            index == JewishCalendar.PESACH_SHENI && customs.tachanunPesachSheni -> pesachSheniTachanun(jc.dayOfWeek, service)
            service == Service.SHACHARIT -> rules.isTachanunRecitedShacharis(plain)
            else -> rules.isTachanunRecitedMincha(plain)
        }
        return day && !o.beitAvel && !o.noTachanun
    }

    private fun pesachSheniTachanun(dayOfWeek: Int, service: Service): Boolean {
        if (!customs.tachanunWeekOfHod) return false
        if (dayOfWeek == Calendar.SATURDAY) return false
        if (dayOfWeek == Calendar.SUNDAY && !customs.tachanunSundays) return false
        if (dayOfWeek == Calendar.FRIDAY && (service == Service.MINCHA || !customs.tachanunFridays)) return false
        return service == Service.SHACHARIT || customs.tachanunMinchaAllYear
    }

    /** Chol HaMoed Shacharit: the day's Torah reading, the Musaf korban and the Hoshana. Called on weekdays only. */
    private fun cholHamoedFacts(jc: JewishCalendar, inIsrael: Boolean): Set<Fact> {
        val f = mutableSetOf<Fact>()
        val day = jc.jewishDayOfMonth
        if (jc.jewishMonth == JewishDate.NISSAN) {
            // Order: 16 שור או כשב, then קדש, אם כסף, פסל לך, and 20 במדבר. A Shabbat on 17-19 takes פסל לך.
            val shabbatInside = (17..19).any { jc.withDay(it).dayOfWeek == Calendar.SATURDAY }
            val middle = if (shabbatInside) listOf(2, 3) else listOf(2, 3, 4)
            val weekdays = (17..19).filter { jc.withDay(it).dayOfWeek != Calendar.SATURDAY }
            val reading = when (day) {
                16 -> 1
                20 -> 5
                else -> middle[weekdays.indexOf(day)]
            }
            f += fact("pesach_reading_$reading")
            return f
        }
        // Sukkot: day k of the festival; 15 Tishrei is day 1, Hoshana Rabba is day 7.
        val k = day - 14
        if (k == 7) {
            f += Fact.HOSHANA_RABBA
            // Outside Israel: days 5, 6 and 7 (ספיקא דיומא); in Israel only the day's own korban.
            f += (if (inIsrael) listOf(7) else listOf(5, 6, 7)).map { fact("reading_korban_$it") }
            val musaf = if (inIsrael) listOf(7) else listOf(6, 7)
            f += musaf.map { fact("musaf_korban_$it") }
            f += Fact.MUSAF_LAST_7
            return f
        }
        val reading = if (inIsrael) listOf(k) else listOf(k - 1, k, k + 1)
        val musaf = if (inIsrael) listOf(k) else listOf(k - 1, k)
        f += reading.map { fact("reading_korban_$it") }
        f += musaf.map { fact("musaf_korban_$it") }
        f += fact("musaf_last_$k")
        val firstDay = jc.withDay(15).dayOfWeek
        val order = HOSHANOT.getValue(firstDay)
        order[k - 1]?.let { f += it }
        return f
    }

    private fun JewishCalendar.withDay(d: Int) = JewishCalendar(jewishYear, jewishMonth, d)

    private fun fact(key: String): Fact = requireNotNull(Fact.fromKey(key)) { "no fact $key" }

    private companion object {
        /** Hoshana for days 1-6 of Sukkot, by the weekday of 15 Tishrei; null = Shabbat (אום נצורה, not shown). */
        val HOSHANOT: Map<Int, List<Fact?>> = mapOf(
            Calendar.MONDAY to listOf(Fact.HOSHANA_LEMAAN, Fact.HOSHANA_EVEN, Fact.HOSHANA_EEROKH, Fact.HOSHANA_OM, Fact.HOSHANA_EL, null),
            Calendar.TUESDAY to listOf(Fact.HOSHANA_LEMAAN, Fact.HOSHANA_EVEN, Fact.HOSHANA_EEROKH, Fact.HOSHANA_EL, null, Fact.HOSHANA_ADON),
            Calendar.THURSDAY to listOf(Fact.HOSHANA_LEMAAN, Fact.HOSHANA_EVEN, null, Fact.HOSHANA_EEROKH, Fact.HOSHANA_EL, Fact.HOSHANA_ADON),
            Calendar.SATURDAY to listOf(null, Fact.HOSHANA_LEMAAN, Fact.HOSHANA_EEROKH, Fact.HOSHANA_EVEN, Fact.HOSHANA_EL, Fact.HOSHANA_ADON),
        )
    }
}
