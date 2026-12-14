package com.husnitalip.rekodauto.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CarRepair
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DiscFull
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Service categories with a sensible default interval used when auto-scheduling the
 * next service. Intervals are typical for Malaysian passenger cars and can be edited.
 */
enum class ServiceCategory(
    val label: String,
    val icon: ImageVector,
    val defaultKm: Int?,
    val defaultMonths: Int?,
) {
    GENERAL("General service", Icons.Rounded.CarRepair, 10_000, 6),
    ENGINE_OIL("Engine oil", Icons.Rounded.OilBarrel, 10_000, 6),
    OIL_FILTER("Oil filter", Icons.Rounded.FilterAlt, 10_000, 6),
    AIR_FILTER("Air filter", Icons.Rounded.Air, 20_000, 12),
    CABIN_FILTER("Cabin filter", Icons.Rounded.Air, 20_000, 12),
    SPARK_PLUGS("Spark plugs", Icons.Rounded.ElectricBolt, 40_000, 24),
    BRAKES("Brakes", Icons.Rounded.DiscFull, 30_000, 24),
    TYRES("Tyres", Icons.Rounded.TireRepair, 40_000, 36),
    ALIGNMENT("Alignment & balancing", Icons.Rounded.Straighten, 10_000, 6),
    BATTERY("Battery", Icons.Rounded.BatteryChargingFull, null, 24),
    TRANSMISSION("Gearbox / ATF", Icons.Rounded.Settings, 40_000, 24),
    COOLANT("Coolant", Icons.Rounded.WaterDrop, 40_000, 24),
    AIRCOND("Aircond", Icons.Rounded.AcUnit, null, 12),
    FUEL_SYSTEM("Fuel system", Icons.Rounded.LocalGasStation, 40_000, 24),
    ROAD_TAX("Road tax", Icons.Rounded.Description, null, 12),
    INSURANCE("Insurance", Icons.Rounded.Shield, null, 12),
    INSPECTION("Inspection / PUSPAKOM", Icons.Rounded.VerifiedUser, null, 12),
    REPAIR("Repair", Icons.Rounded.Build, null, null),
    OTHER("Other", Icons.Rounded.MoreHoriz, null, null);

    companion object {
        fun parse(csv: String): List<ServiceCategory> =
            csv.split(',').mapNotNull { n -> entries.firstOrNull { it.name == n.trim() } }

        fun of(name: String): ServiceCategory = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

fun List<ServiceCategory>.toCsv(): String = joinToString(",") { it.name }
