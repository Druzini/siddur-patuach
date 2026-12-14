package app.siddur.core.condition

import app.siddur.core.day.Fact

class ConditionParseException(message: String) : IllegalArgumentException(message)

/** A "when" expression: facts combined with and / or / not and parentheses ("and" binds tighter). */
sealed interface Condition {
    fun eval(facts: Set<Fact>): Boolean

    data class Is(val fact: Fact) : Condition {
        override fun eval(facts: Set<Fact>) = fact in facts
    }

    data class Not(val inner: Condition) : Condition {
        override fun eval(facts: Set<Fact>) = !inner.eval(facts)
    }

    data class And(val left: Condition, val right: Condition) : Condition {
        override fun eval(facts: Set<Fact>) = left.eval(facts) && right.eval(facts)
    }

    data class Or(val left: Condition, val right: Condition) : Condition {
        override fun eval(facts: Set<Fact>) = left.eval(facts) || right.eval(facts)
    }

    companion object {
        private val token = Regex("""\s*(\(|\)|[a-z_][a-z0-9_]*)""")

        fun parse(src: String): Condition = Parser(src, tokenize(src)).parseAll()

        private fun tokenize(src: String): List<String> {
            val out = mutableListOf<String>()
            var pos = 0
            val trimmed = src.trimEnd()
            while (pos < trimmed.length) {
                val m = token.matchAt(trimmed, pos) ?: throw ConditionParseException("bad character at $pos in '$src'")
                out += m.groupValues[1]
                pos = m.range.last + 1
            }
            return out
        }
    }

    private class Parser(val src: String, val tokens: List<String>) {
        var i = 0

        fun parseAll(): Condition {
            val c = or()
            if (i != tokens.size) throw ConditionParseException("unexpected '${tokens[i]}' in '$src'")
            return c
        }

        private fun peek() = tokens.getOrNull(i)
        private fun take(): String = tokens.getOrNull(i++) ?: throw ConditionParseException("unexpected end of '$src'")

        private fun or(): Condition {
            var c = and()
            while (peek() == "or") { take(); c = Or(c, and()) }
            return c
        }

        private fun and(): Condition {
            var c = unary()
            while (peek() == "and") { take(); c = And(c, unary()) }
            return c
        }

        private fun unary(): Condition = when (val t = take()) {
            "not" -> Not(unary())
            "(" -> or().also { if (take() != ")") throw ConditionParseException("missing ')' in '$src'") }
            "and", "or", ")" -> throw ConditionParseException("unexpected '$t' in '$src'")
            else -> Is(Fact.fromKey(t) ?: throw ConditionParseException("unknown fact '$t' in '$src'"))
        }
    }
}
