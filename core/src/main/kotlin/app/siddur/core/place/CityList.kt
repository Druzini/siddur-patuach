package app.siddur.core.place

import java.text.Normalizer
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The built-in city list (GeoNames), largest first. */
class CityList(private val entries: List<Entry>) {
    @Serializable
    data class Entry(val en: String, val he: String? = null, val lat: Double, val lon: Double, val el: Double, val tz: String, val il: Boolean) {
        fun toPlace() = Place(he ?: en, lat, lon, el, tz, il)
    }

    val cities: List<Place> get() = entries.map { it.toPlace() }

    /** Cities whose Hebrew or English name contains the query (niqqud, accents and case ignored); exact, then prefix, then the rest. */
    fun search(query: String, limit: Int = 30): List<Place> {
        val q = fold(query)
        if (q.isEmpty()) return emptyList()
        fun rank(e: Entry): Int? {
            val names = listOfNotNull(e.he, e.en).map(::fold)
            return when {
                names.any { it == q } -> 0
                names.any { it.startsWith(q) } -> 1
                names.any { it.contains(q) } -> 2
                else -> null
            }
        }
        return entries.mapNotNull { e -> rank(e)?.let { it to e } }
            .sortedBy { it.first } // stable: keeps population order within a rank
            .take(limit).map { it.second.toPlace() }
    }

    /** The closest city within 50 km, or null. */
    fun nearest(lat: Double, lon: Double): Place? =
        entries.map { it to km(lat, lon, it.lat, it.lon) }.filter { it.second <= 50.0 }.minByOrNull { it.second }?.first?.toPlace()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String) = CityList(json.decodeFromString(text))

        private val marks = Regex("[\\u0591-\\u05C7\\p{Mn}]")
        internal fun fold(s: String): String = marks.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "").lowercase().trim()

        private fun km(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = Math.toRadians(1.0)
            val a = sin((lat2 - lat1) * r / 2).pow(2) + cos(lat1 * r) * cos(lat2 * r) * sin((lon2 - lon1) * r / 2).pow(2)
            return 2 * 6371.0 * asin(sqrt(a))
        }
    }
}
