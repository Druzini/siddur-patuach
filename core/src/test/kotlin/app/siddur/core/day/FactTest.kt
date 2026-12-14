package app.siddur.core.day

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FactTest {
    @Test
    fun enumMatchesFactsJson() {
        val file = File(System.getProperty("repoRoot"), "content/facts.json")
        val keys = Json.parseToJsonElement(file.readText()).jsonArray.map { it.jsonPrimitive.content }.toSet()
        assertEquals(keys, Fact.entries.map { it.key }.toSet())
    }
}
