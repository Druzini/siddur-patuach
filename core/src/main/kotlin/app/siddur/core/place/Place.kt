package app.siddur.core.place

import kotlinx.serialization.Serializable

/** Where the user is: everything the zmanim need, plus whether the place follows Israel's customs. */
@Serializable
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Double,
    val timeZoneId: String,
    val inIsrael: Boolean,
) {
    companion object {
        val JERUSALEM = Place("ירושלים", 31.778, 35.235, 754.0, "Asia/Jerusalem", true)
    }
}
