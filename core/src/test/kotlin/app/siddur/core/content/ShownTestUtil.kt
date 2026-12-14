package app.siddur.core.content

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.fail

/** Shared by the text tests (BlessingsTextTest, SpecialTextTest): plain text, id lists and snapshot files. */

/** Text without HTML and niqqud (a maqaf joins words: "את־" becomes "את"). */
internal fun stripMarks(t: String) = t.replace(Regex("<[^>]+>"), "").replace(Regex("[֑-ׇ]"), "")

/** The shown text, joined, without HTML and niqqud. */
internal fun List<Shown>.plainText(): String = filterIsInstance<Shown.Text>().joinToString("\n") { stripMarks(it.text) }

/** One line per item: "§ title" for a section, the paragraph id otherwise. */
internal fun List<Shown>.idLines(): List<String> = map { if (it is Shown.Section) "§ ${it.title}" else (it as Shown.Text).id }

/** Compares [actual] with dir/name.txt; a missing file is written and fails, so it is reviewed before it is accepted. */
internal fun assertSnapshot(dir: File, name: String, actual: String) {
    val file = File(dir, "$name.txt")
    if (!file.exists()) {
        dir.mkdirs(); file.writeText(actual)
        fail("new snapshot ${file.name} written; review it and run again")
    }
    assertEquals(file.readText(), actual, "snapshot ${file.name} changed; review the change, delete the file to accept")
}

/** In docs/review/stage4-blessings.md: BlessingsTextTest writes the part before it, SpecialTextTest the part from it on. */
internal const val SPECIAL_MARKER = "<!-- special prayers: written by SpecialTextTest (-Preview=special) -->\n"
