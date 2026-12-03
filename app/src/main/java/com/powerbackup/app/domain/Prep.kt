package com.powerbackup.app.domain

import androidx.annotation.StringRes
import com.powerbackup.app.R
import com.powerbackup.app.data.SystemKind

enum class PrepPhase(@StringRes val label: Int) {
    BEFORE(R.string.prep_before),
    DURING(R.string.prep_during),
    AFTER(R.string.prep_after),
}

/**
 * One checklist item. [tempC] is filled into the text as a temperature in the user's units.
 * [kinds] limits it to some backup systems; null means it always shows.
 */
data class PrepItem(
    val id: String,
    val phase: PrepPhase,
    @StringRes val text: Int,
    val tempC: Int? = null,
    val kinds: Set<SystemKind>? = null,
    val medicalOnly: Boolean = false,
)

object Prep {
    private val battery = setOf(SystemKind.INVERTER, SystemKind.POWER_STATION, SystemKind.HOME_BATTERY)
    private val generator = setOf(SystemKind.GENERATOR)

    val items = listOf(
        PrepItem("charge_backup", PrepPhase.BEFORE, R.string.prep_charge_backup, kinds = battery),
        PrepItem("gen_test", PrepPhase.BEFORE, R.string.prep_gen_test, kinds = generator),
        PrepItem("gen_fuel", PrepPhase.BEFORE, R.string.prep_gen_fuel, kinds = generator),
        PrepItem("co_alarm", PrepPhase.BEFORE, R.string.prep_co_alarm, kinds = generator),
        PrepItem("phones", PrepPhase.BEFORE, R.string.prep_phones),
        PrepItem("lights", PrepPhase.BEFORE, R.string.prep_lights),
        PrepItem("water", PrepPhase.BEFORE, R.string.prep_water),
        PrepItem("freezer", PrepPhase.BEFORE, R.string.prep_freezer),
        PrepItem("medicine", PrepPhase.BEFORE, R.string.prep_medicine),
        PrepItem("medical_plan", PrepPhase.BEFORE, R.string.prep_medical_plan, medicalOnly = true),
        PrepItem("cash", PrepPhase.BEFORE, R.string.prep_cash),
        PrepItem("food", PrepPhase.BEFORE, R.string.prep_food),
        PrepItem("radio", PrepPhase.BEFORE, R.string.prep_radio),
        PrepItem("car_fuel", PrepPhase.BEFORE, R.string.prep_car_fuel),

        PrepItem("fridge_closed", PrepPhase.DURING, R.string.prep_fridge_closed),
        PrepItem("unplug", PrepPhase.DURING, R.string.prep_unplug),
        PrepItem("essentials_only", PrepPhase.DURING, R.string.prep_essentials_only, kinds = battery),
        PrepItem("gen_outside", PrepPhase.DURING, R.string.prep_gen_outside, kinds = generator),
        PrepItem("gen_refuel", PrepPhase.DURING, R.string.prep_gen_refuel, kinds = generator),
        PrepItem("candles", PrepPhase.DURING, R.string.prep_candles),
        PrepItem("no_grill", PrepPhase.DURING, R.string.prep_no_grill),
        PrepItem("heat_cold", PrepPhase.DURING, R.string.prep_heat_cold),
        PrepItem("check_neighbours", PrepPhase.DURING, R.string.prep_check_neighbours),

        PrepItem("food_check", PrepPhase.AFTER, R.string.prep_food_check, tempC = 4),
        PrepItem("recharge", PrepPhase.AFTER, R.string.prep_recharge, kinds = battery),
        PrepItem("gen_cool", PrepPhase.AFTER, R.string.prep_gen_cool, kinds = generator),
        PrepItem("plug_back", PrepPhase.AFTER, R.string.prep_plug_back),
        PrepItem("restock", PrepPhase.AFTER, R.string.prep_restock),
    )

    fun visible(kind: SystemKind, medical: Boolean): List<PrepItem> =
        items.filter { (it.kinds == null || kind in it.kinds) && (!it.medicalOnly || medical) }
}
