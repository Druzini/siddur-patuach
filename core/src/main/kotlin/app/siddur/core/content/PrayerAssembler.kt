package app.siddur.core.content

import app.siddur.core.day.Fact
import app.siddur.core.day.Service
import app.siddur.core.settings.UserSettings

/** What the prayer screen shows. */
sealed interface Shown {
    data class Section(val title: String) : Shown
    /** [note]: an app-written note (source "app") such as "text not in the source", shown apart from the liturgy. */
    data class Text(val id: String, val kind: Kind, val text: String, val note: Boolean = false) : Shown
}

class PrayerAssembler(private val content: SiddurContent) {

    fun assemble(service: Service, facts: Set<Fact>, s: UserSettings, omerDay: Int = 0): List<Shown> =
        assemble(service.name.lowercase(), facts, s, omerDay)

    /** [omerDay]: today's count of the Omer (1-49); 0 when it is not counted. */
    fun assemble(id: String, facts: Set<Fact>, s: UserSettings, omerDay: Int = 0): List<Shown> {
        val items = content.prayers[id].orEmpty()
        val out = mutableListOf<Shown>()
        for (item in items) {
            if (item.condition?.eval(facts) == false) continue
            when (item) {
                is SiddurContent.Section -> out += Shown.Section(item.title)
                is SiddurContent.Segment -> out += Shown.Text(item.id, item.kind, item.text, item.note)
                is SiddurContent.Group -> item.alternatives.firstOrNull { it.first.eval(facts) }?.second
                    ?.forEach { out += Shown.Text(it.id, it.kind, it.text, it.note) }
                is SiddurContent.Dynamic ->
                    if (item.id == "omer_day") item.texts.getOrNull(omerDay - 1)?.let { out += Shown.Text(it.id, it.kind, it.text, it.note) }
                    else dynamicText(item, s)?.let { out += Shown.Text(item.id, Kind.TEXT, it) }
            }
        }
        return out
    }

    private fun dynamicText(item: SiddurContent.Dynamic, s: UserSettings): String? = when (item.id) {
        "personal_verse" -> s.personalVerse.trim().ifEmpty { null }
        "sick_name" -> s.sickName.trim().ifEmpty { null }?.let { name ->
            item.template?.replace(SICK_PLACEHOLDER, name) ?: name
        }
        else -> null
    }

    companion object {
        /** "(פלוני/פלונית) בֶּן/בַּת (פלונית)" – niqqud order varies, so match loosely. */
        val SICK_PLACEHOLDER = Regex("""\(פלוני/פלונית\).*?\(פלונית\)""")
    }
}
