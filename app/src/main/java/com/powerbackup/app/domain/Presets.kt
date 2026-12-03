package com.powerbackup.app.domain

import android.content.res.Resources
import androidx.annotation.StringRes
import com.powerbackup.app.R
import com.powerbackup.app.data.Appliance
import com.powerbackup.app.domain.Market.AFRICA
import com.powerbackup.app.domain.Market.EUROPE
import com.powerbackup.app.domain.Market.LATIN_AMERICA
import com.powerbackup.app.domain.Market.MIDDLE_EAST
import com.powerbackup.app.domain.Market.NORTH_AMERICA
import com.powerbackup.app.domain.Market.OCEANIA
import com.powerbackup.app.domain.Market.SOUTHEAST_ASIA
import com.powerbackup.app.domain.Market.SOUTH_ASIA

enum class PresetCategory(@StringRes val label: Int) {
    COOLING(R.string.cat_cooling),
    HEATING(R.string.cat_heating),
    LIGHTING(R.string.cat_lighting),
    KITCHEN(R.string.cat_kitchen),
    ENTERTAINMENT(R.string.cat_entertainment),
    WORK(R.string.cat_work),
    HOME(R.string.cat_home),
    MEDICAL(R.string.cat_medical),
}

/**
 * A typical appliance. [markets] limits it to the places where it is common; null means everywhere.
 * Ratings are typical values: users should check the label on their own appliance.
 */
data class Preset(
    val id: String,
    val category: PresetCategory,
    @StringRes val name: Int,
    val watts: Int,
    val hours: Double,
    val surge: Double = 1.0,
    val markets: Set<Market>? = null,
)

object Presets {
    private val fanMarkets = setOf(SOUTH_ASIA, AFRICA, SOUTHEAST_ASIA, MIDDLE_EAST, LATIN_AMERICA)
    private val coldMarkets = setOf(NORTH_AMERICA, EUROPE, OCEANIA)
    private val kettleMarkets = setOf(EUROPE, OCEANIA, AFRICA, SOUTH_ASIA, MIDDLE_EAST)
    private val pumpMarkets = setOf(SOUTH_ASIA, AFRICA, MIDDLE_EAST, SOUTHEAST_ASIA, LATIN_AMERICA)

    val all = listOf(
        Preset("ceiling_fan", PresetCategory.COOLING, R.string.preset_ceiling_fan, 75, 8.0, markets = fanMarkets),
        Preset("bldc_fan", PresetCategory.COOLING, R.string.preset_bldc_fan, 30, 8.0, markets = setOf(SOUTH_ASIA)),
        Preset("stand_fan", PresetCategory.COOLING, R.string.preset_stand_fan, 55, 6.0),
        Preset("air_cooler", PresetCategory.COOLING, R.string.preset_air_cooler, 180, 6.0, 2.0, setOf(SOUTH_ASIA, MIDDLE_EAST)),
        Preset("window_ac", PresetCategory.COOLING, R.string.preset_window_ac, 700, 6.0, 2.5, setOf(NORTH_AMERICA, LATIN_AMERICA)),
        Preset("inverter_ac", PresetCategory.COOLING, R.string.preset_inverter_ac, 1000, 6.0, 1.5),
        Preset("portable_ac", PresetCategory.COOLING, R.string.preset_portable_ac, 1100, 6.0, 2.5, coldMarkets),

        Preset("space_heater", PresetCategory.HEATING, R.string.preset_space_heater, 1500, 4.0, markets = coldMarkets),
        Preset("furnace_blower", PresetCategory.HEATING, R.string.preset_furnace_blower, 600, 8.0, 3.0, setOf(NORTH_AMERICA)),
        Preset("boiler_pump", PresetCategory.HEATING, R.string.preset_boiler_pump, 120, 8.0, 1.5, setOf(EUROPE, OCEANIA)),
        Preset("electric_blanket", PresetCategory.HEATING, R.string.preset_electric_blanket, 100, 6.0, markets = coldMarkets),
        Preset("water_heater", PresetCategory.HEATING, R.string.preset_water_heater, 2000, 1.0),

        Preset("led_bulb", PresetCategory.LIGHTING, R.string.preset_led_bulb, 9, 6.0),
        Preset("led_tube", PresetCategory.LIGHTING, R.string.preset_led_tube, 20, 6.0),
        Preset("cfl", PresetCategory.LIGHTING, R.string.preset_cfl, 18, 6.0, markets = setOf(SOUTH_ASIA, AFRICA, SOUTHEAST_ASIA)),

        Preset("fridge", PresetCategory.KITCHEN, R.string.preset_fridge, 150, 10.0, 3.0),
        Preset("freezer", PresetCategory.KITCHEN, R.string.preset_freezer, 200, 12.0, 3.0),
        Preset("microwave", PresetCategory.KITCHEN, R.string.preset_microwave, 1100, 0.3),
        Preset("kettle", PresetCategory.KITCHEN, R.string.preset_kettle, 2000, 0.2, markets = kettleMarkets),
        Preset("coffee_maker", PresetCategory.KITCHEN, R.string.preset_coffee_maker, 900, 0.3, markets = setOf(NORTH_AMERICA, EUROPE, LATIN_AMERICA, OCEANIA)),
        Preset("rice_cooker", PresetCategory.KITCHEN, R.string.preset_rice_cooker, 700, 0.7, markets = setOf(SOUTHEAST_ASIA, SOUTH_ASIA, AFRICA)),
        Preset("blender", PresetCategory.KITCHEN, R.string.preset_blender, 500, 0.2, 2.0),
        Preset("water_dispenser", PresetCategory.KITCHEN, R.string.preset_water_dispenser, 500, 3.0, markets = setOf(SOUTH_ASIA, MIDDLE_EAST, AFRICA, SOUTHEAST_ASIA)),
        Preset("induction", PresetCategory.KITCHEN, R.string.preset_induction, 1800, 0.7),

        Preset("tv_small", PresetCategory.ENTERTAINMENT, R.string.preset_tv_small, 60, 4.0),
        Preset("tv_large", PresetCategory.ENTERTAINMENT, R.string.preset_tv_large, 110, 4.0),
        Preset("set_top_box", PresetCategory.ENTERTAINMENT, R.string.preset_set_top_box, 15, 4.0),
        Preset("console", PresetCategory.ENTERTAINMENT, R.string.preset_console, 150, 2.0),

        Preset("router", PresetCategory.WORK, R.string.preset_router, 12, 24.0),
        Preset("laptop", PresetCategory.WORK, R.string.preset_laptop, 65, 5.0),
        Preset("desktop", PresetCategory.WORK, R.string.preset_desktop, 250, 5.0),
        Preset("phone_charger", PresetCategory.WORK, R.string.preset_phone_charger, 10, 3.0),

        Preset("water_pump", PresetCategory.HOME, R.string.preset_water_pump, 375, 0.5, 3.0, pumpMarkets),
        Preset("sump_pump", PresetCategory.HOME, R.string.preset_sump_pump, 800, 2.0, 3.0, setOf(NORTH_AMERICA)),
        Preset("well_pump", PresetCategory.HOME, R.string.preset_well_pump, 1000, 1.0, 3.0, setOf(NORTH_AMERICA, LATIN_AMERICA, AFRICA, OCEANIA)),
        Preset("washing_machine", PresetCategory.HOME, R.string.preset_washing_machine, 500, 1.0, 2.0),
        Preset("iron", PresetCategory.HOME, R.string.preset_iron, 1000, 0.3),
        Preset("cctv", PresetCategory.HOME, R.string.preset_cctv, 40, 24.0),
        Preset("garage_door", PresetCategory.HOME, R.string.preset_garage_door, 550, 0.1, 3.0, setOf(NORTH_AMERICA, OCEANIA)),
        Preset("alarm", PresetCategory.HOME, R.string.preset_alarm, 20, 24.0),

        Preset("cpap", PresetCategory.MEDICAL, R.string.preset_cpap, 40, 8.0),
        Preset("cpap_humid", PresetCategory.MEDICAL, R.string.preset_cpap_humid, 90, 8.0),
        Preset("bipap", PresetCategory.MEDICAL, R.string.preset_bipap, 70, 8.0),
        Preset("oxygen", PresetCategory.MEDICAL, R.string.preset_oxygen, 300, 24.0, 2.0),
        Preset("insulin_fridge", PresetCategory.MEDICAL, R.string.preset_insulin_fridge, 60, 24.0, 2.0),
        Preset("nebulizer", PresetCategory.MEDICAL, R.string.preset_nebulizer, 80, 1.0),
        Preset("ventilator", PresetCategory.MEDICAL, R.string.preset_ventilator, 100, 24.0),
        Preset("suction", PresetCategory.MEDICAL, R.string.preset_suction, 90, 1.0),
        Preset("wheelchair", PresetCategory.MEDICAL, R.string.preset_wheelchair, 250, 8.0),
    )

    val medical: List<Preset> = all.filter { it.category == PresetCategory.MEDICAL }

    /** Presets common in [market], grouped by category in display order. */
    fun forMarket(market: Market): Map<PresetCategory, List<Preset>> =
        all.filter { it.markets == null || market in it.markets }.groupBy { it.category }

    fun byId(id: String): Preset = all.first { it.id == id }

    /** A typical household for [market], loaded on first run so the calculators show something meaningful. */
    fun starter(market: Market, res: Resources): List<Appliance> {
        fun a(id: String, qty: Int = 1, onBackup: Boolean = true): Appliance {
            val p = byId(id)
            return Appliance(name = res.getString(p.name), watts = p.watts, quantity = qty, hoursPerDay = p.hours, surgeFactor = p.surge, onBackup = onBackup)
        }
        return when (market) {
            NORTH_AMERICA -> listOf(
                a("fridge"), a("led_bulb", 6), a("router"), a("tv_large"), a("laptop"), a("phone_charger", 3),
                a("furnace_blower", onBackup = false), a("sump_pump", onBackup = false), a("microwave", onBackup = false),
            )
            EUROPE, OCEANIA -> listOf(
                a("fridge"), a("led_bulb", 6), a("router"), a("tv_small"), a("laptop"), a("phone_charger", 2),
                a("boiler_pump"), a("kettle", onBackup = false),
            )
            LATIN_AMERICA, SOUTHEAST_ASIA -> listOf(
                a("stand_fan", 2), a("led_bulb", 6), a("router"), a("tv_small"), a("fridge"), a("phone_charger", 3),
                a(if (market == SOUTHEAST_ASIA) "rice_cooker" else "microwave", onBackup = false),
            )
            AFRICA -> listOf(
                a("ceiling_fan", 2), a("led_bulb", 6), a("router"), a("tv_small"), a("laptop"), a("phone_charger", 3),
                a("fridge", onBackup = false), a("freezer", onBackup = false),
            )
            SOUTH_ASIA, MIDDLE_EAST -> listOf(
                a("ceiling_fan", 3), a("led_bulb", 6), a("tv_small"), a("router"), a("laptop"), a("phone_charger", 2),
                a("fridge", onBackup = false),
            )
        }
    }
}
