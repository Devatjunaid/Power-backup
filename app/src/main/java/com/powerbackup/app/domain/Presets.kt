package com.powerbackup.app.domain

import com.powerbackup.app.data.Appliance

data class Preset(val category: String, val name: String, val watts: Int, val hours: Double, val surge: Double = 1.0)

/** Typical ratings; users should check the label on their own appliance. */
object Presets {
    val all = listOf(
        Preset("Cooling", "Ceiling fan", 75, 8.0),
        Preset("Cooling", "BLDC ceiling fan", 30, 8.0),
        Preset("Cooling", "Pedestal fan", 55, 6.0),
        Preset("Cooling", "Air cooler", 180, 6.0, 2.0),
        Preset("Cooling", "Inverter AC 1 ton", 1000, 6.0, 1.5),
        Preset("Lighting", "LED bulb", 9, 6.0),
        Preset("Lighting", "LED tube light", 20, 6.0),
        Preset("Lighting", "CFL", 18, 6.0),
        Preset("Kitchen", "Refrigerator", 150, 10.0, 3.0),
        Preset("Kitchen", "Deep freezer", 200, 12.0, 3.0),
        Preset("Kitchen", "Microwave", 1200, 0.3),
        Preset("Kitchen", "Mixer / blender", 500, 0.2, 2.0),
        Preset("Kitchen", "Water dispenser", 500, 3.0),
        Preset("Entertainment", "LED TV 32\"", 60, 4.0),
        Preset("Entertainment", "LED TV 43\"", 90, 4.0),
        Preset("Entertainment", "Set-top box", 15, 4.0),
        Preset("Work", "Wi-Fi router", 12, 24.0),
        Preset("Work", "Laptop charger", 65, 5.0),
        Preset("Work", "Desktop PC + monitor", 250, 5.0),
        Preset("Work", "Phone charger", 10, 3.0),
        Preset("Home", "Water pump 0.5 HP", 375, 0.5, 3.0),
        Preset("Home", "Washing machine", 500, 1.0, 2.0),
        Preset("Home", "Iron", 1000, 0.3),
        Preset("Home", "CCTV system", 40, 24.0),
    )

    val categories: List<String> = all.map { it.category }.distinct()

    /** Starter household loaded on first run so the calculators show something meaningful. */
    val starter = listOf(
        Appliance(name = "Ceiling fan", watts = 75, quantity = 3, hoursPerDay = 8.0),
        Appliance(name = "LED bulb", watts = 9, quantity = 6, hoursPerDay = 6.0),
        Appliance(name = "LED TV 32\"", watts = 60, quantity = 1, hoursPerDay = 4.0),
        Appliance(name = "Wi-Fi router", watts = 12, quantity = 1, hoursPerDay = 24.0),
        Appliance(name = "Refrigerator", watts = 150, quantity = 1, hoursPerDay = 10.0, surgeFactor = 3.0, onBackup = false),
        Appliance(name = "Laptop charger", watts = 65, quantity = 1, hoursPerDay = 5.0),
        Appliance(name = "Phone charger", watts = 10, quantity = 2, hoursPerDay = 3.0),
    )
}
