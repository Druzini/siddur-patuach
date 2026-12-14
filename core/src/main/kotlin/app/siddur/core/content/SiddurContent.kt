package app.siddur.core.content

import app.siddur.core.condition.Condition
import app.siddur.core.day.Fact
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class Kind { TEXT, INSTRUCTION, HEADING }

enum class PrayerGroup { DAILY, BLESSINGS, MORE_BLESSINGS, SPECIAL }

/** A question the user answers before the prayer (for example "with a zimun"); the answer is the fact. */
data class Choice(val fact: Fact, val label: String)

data class CatalogEntry(val id: String, val title: String, val group: PrayerGroup, val choices: List<Choice>)

@Serializable
data class Source(val title: String, val license: String, val url: String)

@Serializable
data class RawSegment(val id: String, val kind: String, val text: String, val source: String, @SerialName("when") val whenExpr: String? = null)

@Serializable
data class RawAlternative(@SerialName("when") val whenExpr: String, val segments: List<RawSegment>)

@Serializable
data class RawItem(
    val type: String,
    val id: String? = null,
    val title: String? = null,
    val kind: String? = null,
    val text: String? = null,
    val source: String? = null,
    @SerialName("when") val whenExpr: String? = null,
    val alternatives: List<RawAlternative>? = null,
    val texts: List<RawSegment>? = null,
)

@Serializable
private data class RawChoice(val fact: String, val label: String)

@Serializable
private data class RawCatalogEntry(val id: String, val title: String, val group: String, val choices: List<RawChoice> = emptyList())

@Serializable
private data class RawContent(val version: Int, val sources: List<Source>, val prayers: Map<String, List<RawItem>>, val catalog: List<RawCatalogEntry> = emptyList())

/** The siddur asset (app/src/main/assets/siddur_sefard.json, built by content/pipeline/build.py), with conditions parsed once. */
class SiddurContent private constructor(
    val sources: List<Source>,
    val prayers: Map<String, List<Item>>,
    val catalog: List<CatalogEntry>,
) {

    sealed interface Item { val condition: Condition? }
    data class Section(val title: String, override val condition: Condition?) : Item
    /** [note]: written by the app itself (source "app", e.g. "text not in the source"), not liturgy. */
    data class Segment(val id: String, val kind: Kind, val text: String, override val condition: Condition?, val note: Boolean = false) : Item
    data class Group(val id: String, val alternatives: List<Pair<Condition, List<Segment>>>, override val condition: Condition?) : Item
    /** [template] is the text with a placeholder (sick name); [texts] are the candidates of which one is picked (the omer count). */
    data class Dynamic(val id: String, val template: String?, val texts: List<Segment>, override val condition: Condition?) : Item

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun load(text: String): SiddurContent {
            val raw = json.decodeFromString(RawContent.serializer(), text)
            val prayers = raw.prayers.mapValues { (_, items) -> items.map(::toItem) }
            return SiddurContent(raw.sources, prayers, raw.catalog.map(::toEntry))
        }

        private fun toEntry(r: RawCatalogEntry) = CatalogEntry(
            r.id, r.title, PrayerGroup.valueOf(r.group.uppercase()),
            r.choices.map { Choice(requireNotNull(Fact.fromKey(it.fact)) { "unknown fact ${it.fact} in choices of ${r.id}" }, it.label) },
        )

        private fun cond(expr: String?) = expr?.let(Condition::parse)
        private fun kind(k: String?) = Kind.valueOf(requireNotNull(k).uppercase())
        private fun seg(r: RawSegment) = Segment(r.id, kind(r.kind), r.text, cond(r.whenExpr), r.source == "app")

        private fun toItem(r: RawItem): Item = when (r.type) {
            "section" -> Section(requireNotNull(r.title), cond(r.whenExpr))
            "segment" -> Segment(requireNotNull(r.id), kind(r.kind), requireNotNull(r.text), cond(r.whenExpr), r.source == "app")
            "group" -> Group(requireNotNull(r.id), requireNotNull(r.alternatives).map { Condition.parse(it.whenExpr) to it.segments.map(::seg) }, cond(r.whenExpr))
            "dynamic" -> Dynamic(requireNotNull(r.id), r.text, r.texts.orEmpty().map(::seg), cond(r.whenExpr))
            else -> error("unknown item type ${r.type}")
        }
    }
}
