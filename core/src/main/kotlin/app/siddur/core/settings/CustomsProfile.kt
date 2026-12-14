package app.siddur.core.settings

import com.kosherjava.zmanim.hebrewcalendar.TefilaRules
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where Kiddush Levana ends: 15 days after the molad, or at half the time between two molads. */
enum class LevanaEnd { FIFTEEN_DAYS, HALF_MONTH }

/** Community customs, one switch each (mirrors KosherJava TefilaRules' tachanun settings). */
@Serializable
data class CustomsProfile(
    val tachanunEndOfTishrei: Boolean,
    val tachanunWeekAfterShavuos: Boolean,
    val tachanun13SivanOutOfIsrael: Boolean,
    val tachanunPesachSheni: Boolean,
    val tachanun15IyarOutOfIsrael: Boolean,
    val tachanunMinchaErevLagBaomer: Boolean,
    val tachanunShivasYemeiHamiluim: Boolean,
    val tachanunWeekOfHod: Boolean,
    val tachanunWeekOfPurim: Boolean,
    val tachanunFridays: Boolean,
    val tachanunSundays: Boolean,
    val tachanunMinchaAllYear: Boolean,
    val hallelOnNationalHolidays: Boolean,
    /** Kiddush Levana starts this many days (3 or 7) after the molad. */
    val kiddushLevanaFromDays: Int = 7,
    val kiddushLevanaUntil: LevanaEnd = LevanaEnd.FIFTEEN_DAYS,
) {
    /** Only the offered values: a Kiddush Levana start that is not 3 or 7 days falls back to the default (7). */
    fun validated(): CustomsProfile =
        if (kiddushLevanaFromDays in LEVANA_FROM_DAYS) this else copy(kiddushLevanaFromDays = 7)

    fun toTefilaRules(): TefilaRules = TefilaRules().also {
        it.isTachanunRecitedEndOfTishrei = tachanunEndOfTishrei
        it.isTachanunRecitedWeekAfterShavuos = tachanunWeekAfterShavuos
        it.isTachanunRecited13SivanOutOfIsrael = tachanun13SivanOutOfIsrael
        it.isTachanunRecitedPesachSheni = tachanunPesachSheni
        it.isTachanunRecited15IyarOutOfIsrael = tachanun15IyarOutOfIsrael
        it.isTachanunRecitedMinchaErevLagBaomer = tachanunMinchaErevLagBaomer
        it.isTachanunRecitedShivasYemeiHamiluim = tachanunShivasYemeiHamiluim
        it.isTachanunRecitedWeekOfHod = tachanunWeekOfHod
        it.isTachanunRecitedWeekOfPurim = tachanunWeekOfPurim
        it.isTachanunRecitedFridays = tachanunFridays
        it.isTachanunRecitedSundays = tachanunSundays
        it.isTachanunRecitedMinchaAllYear = tachanunMinchaAllYear
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** The days after the molad from which Kiddush Levana may be said. */
        val LEVANA_FROM_DAYS = listOf(3, 7)

        fun load(text: String): CustomsProfile = json.decodeFromString(serializer(), text).validated()

        /** Proposed classic-Sefard defaults; same values as content/customs/sefard_default.json. To be confirmed by the user. */
        val SEFARD_DEFAULT = CustomsProfile(
            tachanunEndOfTishrei = false,
            tachanunWeekAfterShavuos = false,
            tachanun13SivanOutOfIsrael = false,
            tachanunPesachSheni = false,
            tachanun15IyarOutOfIsrael = false,
            tachanunMinchaErevLagBaomer = false,
            tachanunShivasYemeiHamiluim = false,
            tachanunWeekOfHod = true,
            tachanunWeekOfPurim = true,
            tachanunFridays = true,
            tachanunSundays = true,
            tachanunMinchaAllYear = true,
            hallelOnNationalHolidays = false,
        )
    }
}
