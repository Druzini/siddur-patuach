package app.siddur.core.reminders

import app.siddur.core.zmanim.Zman
import kotlinx.serialization.Serializable

enum class Kind { ZMAN, OMER }

/**
 * A daily reminder. ZMAN: [minutesBefore] the chosen time. OMER: each night of the omer, [minutesBefore] minutes
 * *after* nightfall (or after the end of Shabbat / Yom Tov).
 */
@Serializable
data class Reminder(
    val id: String,
    val kind: Kind,
    val zman: Zman? = null,
    val minutesBefore: Int = 0,
    val enabled: Boolean = true,
)
