package com.amdbuysell.app.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/** Top-level categories modelled on OLX India. */
enum class Category(val label: String, val icon: ImageVector) {
    CARS("Cars", Icons.Filled.DirectionsCar),
    PROPERTIES("Properties", Icons.Filled.Home),
    MOBILES("Mobiles", Icons.Filled.PhoneAndroid),
    JOBS("Jobs", Icons.Filled.Work),
    BIKES("Bikes", Icons.Filled.TwoWheeler),
    ELECTRONICS("Electronics & Appliances", Icons.Filled.Tv),
    COMMERCIAL("Commercial Vehicles", Icons.Filled.LocalShipping),
    FURNITURE("Furniture", Icons.Filled.Chair),
    FASHION("Fashion", Icons.Filled.Checkroom),
    BOOKS("Books, Sports & Hobbies", Icons.Filled.MenuBook),
    PETS("Pets", Icons.Filled.Pets),
    SERVICES("Services", Icons.Filled.Build),
}

enum class Condition(val label: String) { NEW("New"), LIKE_NEW("Like new"), GOOD("Good"), FAIR("Fair") }

enum class SortOption(val label: String) {
    NEWEST("Newest first"), PRICE_LOW("Price: low to high"), PRICE_HIGH("Price: high to low")
}

object AdStatus {
    const val ACTIVE = "active"
    const val SOLD = "sold"
    const val HIDDEN = "hidden" // hidden by moderation or by owner
}

/** Localities of Ahmedabad. Extend freely via pull request. */
object Ahmedabad {
    const val CITY = "Ahmedabad"
    val localities = listOf(
        "Navrangpura", "Satellite", "Bopal", "Prahlad Nagar", "Vastrapur", "Maninagar",
        "Naranpura", "Gota", "Chandkheda", "Thaltej", "Bodakdev", "SG Highway",
        "Ghatlodia", "Vastral", "Naroda", "Nikol", "Paldi", "Ellisbridge", "Ambawadi",
        "Memnagar", "Sabarmati", "Ranip", "Shahibaug", "Isanpur", "Odhav", "Sarkhej",
        "Jodhpur", "Ashram Road", "Law Garden", "Gandhinagar Highway", "Science City",
        "South Bopal", "Shela", "Ognaj", "Rakhial", "Bapunagar", "Vatva", "Juhapura",
    ).sorted()
}

object Limits {
    const val MAX_IMAGES = 8
    const val TITLE_MIN = 8
    const val TITLE_MAX = 70
    const val DESC_MIN = 20
    const val DESC_MAX = 1000
    const val MAX_PRICE = 1_000_000_000L
    const val PAGE_SIZE = 20L
}
