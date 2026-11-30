
package com.example.mobile_celcat

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

data class BuildingCoordinates(
    val lat: Double,
    val lng: Double
)

object CampusBuildings {

    private val buildings = mapOf(
        // Campus A
        "A4" to BuildingCoordinates(51.7545871, 19.4543831),
        "A5" to BuildingCoordinates(51.7542317, 19.4549062),
        "A6" to BuildingCoordinates(51.7540954, 19.4537675),
        "A8" to BuildingCoordinates(51.7533510, 19.4528648),
        "A9" to BuildingCoordinates(51.7535228, 19.4535123),
        "A10" to BuildingCoordinates(51.7526244, 19.4534709),
        "A11" to BuildingCoordinates(51.7532247, 19.4536750),
        "A12" to BuildingCoordinates(51.7530549, 19.4543257),
        "A13" to BuildingCoordinates(51.7523914, 19.4537611),
        "A14" to BuildingCoordinates(51.7530805, 19.4551423),
        "A15" to BuildingCoordinates(51.7528515, 19.4552635),
        "A16" to BuildingCoordinates(51.755033, 19.451686),
        "IFE" to BuildingCoordinates(51.755033, 19.451686),
        "A18" to BuildingCoordinates(51.7548076, 19.4515509),
        "A19" to BuildingCoordinates(51.7538754, 19.4520896),
        "A20" to BuildingCoordinates(51.7533188, 19.4523058),
        "A21" to BuildingCoordinates(51.7530253, 19.4516761),
        "A22" to BuildingCoordinates(51.7526238, 19.4524651),
        "A24" to BuildingCoordinates(51.7544882, 19.4507961),
        "A26" to BuildingCoordinates(51.7540820, 19.4505040),
        "A27" to BuildingCoordinates(51.7537838, 19.4509668),
        "A33" to BuildingCoordinates(51.7527975, 19.4501664),
        "A34" to BuildingCoordinates(51.7546379, 19.4496290),
        "A1" to BuildingCoordinates(51.7552038, 19.4526452),
        "A2" to BuildingCoordinates(51.7546779, 19.4527564),
        "A3" to BuildingCoordinates(51.7548280, 19.4538154),

        // Campus B
        "B4" to BuildingCoordinates(51.7479841, 19.4558067),
        "B5" to BuildingCoordinates(51.7478949, 19.4553667),
        "B6" to BuildingCoordinates(51.7477586, 19.4529922),
        "B7" to BuildingCoordinates(51.7476506, 19.4525142),
        "B9" to BuildingCoordinates(51.7471621, 19.4539709),
        "B10" to BuildingCoordinates(51.7473030, 19.4553592),
        "B11" to BuildingCoordinates(51.7473406, 19.4559888),
        "B12" to BuildingCoordinates(51.7471574, 19.4550860),
        "B13" to BuildingCoordinates(51.7468286, 19.4542212),
        "B14" to BuildingCoordinates(51.7464717, 19.4552378),
        "B15" to BuildingCoordinates(51.7464498, 19.4552264),
        "B16" to BuildingCoordinates(51.7464481, 19.4531061),
        "B17" to BuildingCoordinates(51.7460113, 19.4546385),
        "B18" to BuildingCoordinates(51.7460161, 19.4555488),
        "B19" to BuildingCoordinates(51.7471551, 19.4558568),
        "B20" to BuildingCoordinates(51.7458371, 19.4567604),
        "B22" to BuildingCoordinates(51.7456373, 19.4548533),
        "Language" to BuildingCoordinates(51.7454065, 19.4514924),
        "B25" to BuildingCoordinates(51.7454065, 19.4514924),
        "B28" to BuildingCoordinates(51.7465989, 19.4520423),
        "B2" to BuildingCoordinates(51.7489564, 19.4545853),
        "B3" to BuildingCoordinates(51.7485806, 19.4531135),

        // Campus C
        "C3" to BuildingCoordinates(51.7452072, 19.4500145)
    )

    /**
     * Finds the first recognized building code in the location string.
     */
    fun findBuilding(location: String?): BuildingCoordinates? {
        if (location.isNullOrBlank()) return null

        return buildings.entries
            .mapNotNull { (name, coordinates) ->
                val regex = Regex(
                    Regex.escape(name) + """(?![A-Za-z])""",
                    RegexOption.IGNORE_CASE
                )

                regex.find(location)?.let {
                    Triple(it.range.first, name.length, coordinates)
                }
            }
            .minByOrNull { it.first }
            ?.third
    }

    /**
     * Opens Google Maps at the recognized building coordinates.
     */
    fun openGoogleMaps(context: Context, location: String?) {
        val building = findBuilding(location)

        if (building == null) {
            Toast.makeText(
                context,
                "No recognized building location",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val uri = Uri.parse(
            "https://www.google.com/maps/search/?api=1&query=${building.lat},${building.lng}"
        )

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Google Maps not installed: open in browser instead
            val browserIntent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(browserIntent)
        }
    }
}
