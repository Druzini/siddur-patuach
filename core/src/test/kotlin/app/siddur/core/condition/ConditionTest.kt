package app.siddur.core.condition

import app.siddur.core.day.Fact.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ConditionTest {
    @Test
    fun notAndCombination() {
        val c = Condition.parse("rosh_chodesh and not shacharit")
        assertTrue(c.eval(setOf(ROSH_CHODESH, MAARIV)))
        assertFalse(c.eval(setOf(ROSH_CHODESH, SHACHARIT)))
    }

    @Test
    fun andBindsTighterThanOr() {
        val c = Condition.parse("chanukah or purim and taanit_tzibur")
        assertTrue(c.eval(setOf(CHANUKAH)))
        assertFalse(c.eval(setOf(PURIM)))
        assertTrue(c.eval(setOf(PURIM, TAANIT_TZIBUR)))
    }

    @Test
    fun parenthesesOverride() {
        val c = Condition.parse("(chanukah or purim) and taanit_tzibur")
        assertFalse(c.eval(setOf(CHANUKAH)))
        assertTrue(c.eval(setOf(CHANUKAH, TAANIT_TZIBUR)))
    }

    @Test
    fun nestedNotWithParentheses() {
        val c = Condition.parse("not yachid_mode and (rosh_chodesh or not chanukah)")
        assertTrue(c.eval(setOf(ROSH_CHODESH, CHANUKAH)))
        assertFalse(c.eval(setOf(CHANUKAH)))
        assertFalse(c.eval(setOf(YACHID_MODE)))
        assertEquals(true, c.eval(emptySet()))
    }

    @Test
    fun unknownIdentifierFails() {
        assertThrows<ConditionParseException> { Condition.parse("rosh_chodsh") }
    }

    @Test
    fun danglingOperatorFails() {
        assertThrows<ConditionParseException> { Condition.parse("rosh_chodesh and") }
        assertThrows<ConditionParseException> { Condition.parse("(rosh_chodesh") }
    }
}
