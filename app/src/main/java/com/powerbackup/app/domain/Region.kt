package com.powerbackup.app.domain

import androidx.annotation.StringRes
import com.powerbackup.app.R
import java.util.Locale
import kotlin.math.roundToInt

/** Broad markets that share appliance types and wiring habits. Used to pick presets and starter loads. */
enum class Market { NORTH_AMERICA, LATIN_AMERICA, EUROPE, AFRICA, MIDDLE_EAST, SOUTH_ASIA, SOUTHEAST_ASIA, OCEANIA }

enum class UnitSystem { METRIC, US }

/** A city with its approximate yearly average peak sun hours (kWh/m²/day on a tilted panel). */
data class City(val name: String, val sunHours: Double)

/**
 * Where the user lives. Sets grid voltage, currency, units, appliance presets and solar defaults.
 * Every value can still be changed by hand afterwards.
 */
enum class Region(
    @StringRes val label: Int,
    val countries: Set<String>,
    val volts: Int,
    val currency: String,
    val units: UnitSystem,
    val market: Market,
    val sunHours: Double,
    val cities: List<City>,
) {
    US(R.string.region_us, setOf("US", "PR"), 120, "$", UnitSystem.US, Market.NORTH_AMERICA, 4.8,
        listOf(City("Phoenix", 6.5), City("Los Angeles", 5.6), City("Miami", 5.2), City("Houston", 4.8), City("Denver", 5.5), City("New York", 4.2), City("Chicago", 4.1), City("Seattle", 3.6))),
    CANADA(R.string.region_canada, setOf("CA"), 120, "$", UnitSystem.METRIC, Market.NORTH_AMERICA, 3.9,
        listOf(City("Calgary", 4.4), City("Toronto", 3.9), City("Montréal", 3.8), City("Vancouver", 3.4))),
    MEXICO(R.string.region_mexico, setOf("MX"), 127, "$", UnitSystem.METRIC, Market.LATIN_AMERICA, 5.4,
        listOf(City("Monterrey", 5.2), City("Mexico City", 5.4), City("Guadalajara", 5.7), City("Mérida", 5.3))),
    BRAZIL(R.string.region_brazil, setOf("BR"), 127, "R$", UnitSystem.METRIC, Market.LATIN_AMERICA, 4.9,
        listOf(City("Fortaleza", 5.6), City("Brasília", 5.3), City("Rio de Janeiro", 4.9), City("São Paulo", 4.6), City("Porto Alegre", 4.4))),
    LATAM(R.string.region_latam, setOf("AR", "CL", "CO", "PE", "VE", "EC", "BO", "PY", "UY", "GT", "HN", "SV", "NI", "CR", "PA", "DO", "CU", "JM", "HT"),
        220, "$", UnitSystem.METRIC, Market.LATIN_AMERICA, 5.0,
        listOf(City("Lima", 5.0), City("Bogotá", 4.4), City("Santiago", 5.4), City("Buenos Aires", 4.6), City("Caracas", 5.2))),
    UK(R.string.region_uk, setOf("GB", "IE"), 230, "£", UnitSystem.METRIC, Market.EUROPE, 2.7,
        listOf(City("London", 2.8), City("Manchester", 2.5), City("Glasgow", 2.3), City("Dublin", 2.5))),
    EUROPE(R.string.region_europe, setOf("DE", "FR", "ES", "IT", "PT", "NL", "BE", "AT", "CH", "PL", "CZ", "SE", "NO", "DK", "FI", "GR", "RO", "HU", "BG", "HR", "SK", "SI", "RS", "UA", "LT", "LV", "EE", "LU"),
        230, "€", UnitSystem.METRIC, Market.EUROPE, 3.3,
        listOf(City("Seville", 5.4), City("Madrid", 5.0), City("Lisbon", 4.9), City("Rome", 4.4), City("Paris", 3.1), City("Berlin", 2.9), City("Warsaw", 2.9), City("Stockholm", 2.6))),
    NIGERIA(R.string.region_nigeria, setOf("NG"), 230, "₦", UnitSystem.METRIC, Market.AFRICA, 5.0,
        listOf(City("Kano", 6.0), City("Abuja", 5.4), City("Ibadan", 4.8), City("Lagos", 4.6), City("Port Harcourt", 4.3))),
    SOUTH_AFRICA(R.string.region_south_africa, setOf("ZA", "BW", "NA", "ZW", "ZM", "MZ", "LS", "SZ"), 230, "R", UnitSystem.METRIC, Market.AFRICA, 5.6,
        listOf(City("Johannesburg", 5.8), City("Pretoria", 5.8), City("Cape Town", 5.5), City("Durban", 4.8))),
    EAST_AFRICA(R.string.region_east_africa, setOf("KE", "TZ", "UG", "RW", "ET", "SO", "SS", "BI"), 240, "KSh", UnitSystem.METRIC, Market.AFRICA, 5.4,
        listOf(City("Nairobi", 5.5), City("Mombasa", 5.6), City("Dar es Salaam", 5.2), City("Kampala", 5.0), City("Addis Ababa", 5.6))),
    AFRICA(R.string.region_africa, setOf("GH", "CM", "CI", "SN", "ML", "BF", "NE", "TD", "SD", "CD", "CG", "GA", "AO", "BJ", "TG", "SL", "LR", "GN", "MW", "MG"),
        230, "", UnitSystem.METRIC, Market.AFRICA, 5.3,
        listOf(City("Accra", 4.9), City("Dakar", 5.8), City("Kinshasa", 4.4), City("Luanda", 5.0))),
    MIDDLE_EAST(R.string.region_middle_east, setOf("AE", "SA", "QA", "KW", "BH", "OM", "JO", "LB", "IQ", "IR", "SY", "YE", "EG", "LY", "TN", "DZ", "MA", "TR", "IL", "PS"),
        230, "", UnitSystem.METRIC, Market.MIDDLE_EAST, 5.8,
        listOf(City("Riyadh", 6.2), City("Dubai", 5.8), City("Cairo", 5.9), City("Baghdad", 5.6), City("Casablanca", 5.4), City("Istanbul", 4.0))),
    INDIA(R.string.region_india, setOf("IN", "NP", "LK", "BT", "MV"), 230, "₹", UnitSystem.METRIC, Market.SOUTH_ASIA, 5.2,
        listOf(City("Jaipur", 5.8), City("Ahmedabad", 5.6), City("Delhi", 5.2), City("Bengaluru", 5.3), City("Mumbai", 5.0), City("Chennai", 5.2), City("Kolkata", 4.6))),
    PAKISTAN(R.string.region_pakistan, setOf("PK", "AF"), 230, "Rs", UnitSystem.METRIC, Market.SOUTH_ASIA, 5.4,
        listOf(City("Quetta", 6.1), City("Karachi", 5.6), City("Multan", 5.4), City("Lahore", 5.1), City("Islamabad", 5.0), City("Peshawar", 5.0))),
    BANGLADESH(R.string.region_bangladesh, setOf("BD", "MM"), 220, "৳", UnitSystem.METRIC, Market.SOUTH_ASIA, 4.6,
        listOf(City("Rajshahi", 4.9), City("Dhaka", 4.6), City("Chattogram", 4.6), City("Khulna", 4.7))),
    PHILIPPINES(R.string.region_philippines, setOf("PH"), 220, "₱", UnitSystem.METRIC, Market.SOUTHEAST_ASIA, 4.8,
        listOf(City("Manila", 4.8), City("Cebu", 5.0), City("Davao", 4.9), City("Baguio", 4.4))),
    INDONESIA(R.string.region_indonesia, setOf("ID", "TL"), 220, "Rp", UnitSystem.METRIC, Market.SOUTHEAST_ASIA, 4.5,
        listOf(City("Surabaya", 4.9), City("Bali", 5.0), City("Jakarta", 4.4), City("Bandung", 4.3), City("Medan", 4.3))),
    SOUTHEAST_ASIA(R.string.region_southeast_asia, setOf("VN", "TH", "MY", "KH", "LA", "SG", "BN"), 220, "", UnitSystem.METRIC, Market.SOUTHEAST_ASIA, 4.8,
        listOf(City("Bangkok", 4.9), City("Ho Chi Minh City", 4.8), City("Hanoi", 3.8), City("Kuala Lumpur", 4.5))),
    AUSTRALIA(R.string.region_australia, setOf("AU", "NZ", "FJ", "PG"), 230, "$", UnitSystem.METRIC, Market.OCEANIA, 4.8,
        listOf(City("Perth", 5.8), City("Brisbane", 5.3), City("Sydney", 5.0), City("Adelaide", 5.0), City("Melbourne", 4.2), City("Auckland", 4.2))),
    OTHER(R.string.region_other, emptySet(), 230, "", UnitSystem.METRIC, Market.SOUTH_ASIA, 4.5, emptyList());

    companion object {
        /** Best guess from the phone's locale, used before the user picks one. */
        fun guess(locale: Locale = Locale.getDefault()): Region {
            val country = locale.country.uppercase()
            return entries.firstOrNull { country in it.countries } ?: OTHER
        }

        fun fromName(name: String?): Region? = entries.firstOrNull { it.name == name }
    }
}

/** Unit conversions for display. Everything is stored in metric. */
object Units {
    private const val L_PER_GAL = 3.785411784

    fun fuelVolume(liters: Double, units: UnitSystem): Double = if (units == UnitSystem.US) liters / L_PER_GAL else liters
    fun litersFrom(value: Double, units: UnitSystem): Double = if (units == UnitSystem.US) value * L_PER_GAL else value
    fun fuelUnit(units: UnitSystem): String = if (units == UnitSystem.US) "gal" else "L"

    /** Price per litre to price per display unit (gallon in the US). */
    fun pricePerUnit(perLiter: Double, units: UnitSystem): Double = if (units == UnitSystem.US) perLiter * L_PER_GAL else perLiter
    fun pricePerLiter(perUnit: Double, units: UnitSystem): Double = if (units == UnitSystem.US) perUnit / L_PER_GAL else perUnit

    fun area(m2: Double, units: UnitSystem): String =
        if (units == UnitSystem.US) "${Fmt.int(m2 * 10.7639)} ft²" else "${Fmt.num(m2)} m²"

    fun temp(celsius: Int, units: UnitSystem): String =
        if (units == UnitSystem.US) "${(celsius * 9 / 5.0 + 32).roundToInt()} °F" else "$celsius °C"

    /** Smallest common AWG / kcmil size with at least the copper area of [mm2]. */
    fun awg(mm2: Int): String = when {
        mm2 <= 10 -> "6 AWG"
        mm2 <= 16 -> "4 AWG"
        mm2 <= 25 -> "2 AWG"
        mm2 <= 35 -> "1 AWG"
        mm2 <= 50 -> "1/0 AWG"
        mm2 <= 70 -> "3/0 AWG"
        mm2 <= 95 -> "4/0 AWG"
        mm2 <= 120 -> "250 kcmil"
        mm2 <= 150 -> "300 kcmil"
        mm2 <= 185 -> "400 kcmil"
        else -> "500 kcmil"
    }

    fun cable(mm2: Int, units: UnitSystem): String = if (units == UnitSystem.US) awg(mm2) else "$mm2 mm²"
}
