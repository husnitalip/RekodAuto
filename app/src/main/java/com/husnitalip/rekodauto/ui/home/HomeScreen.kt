package com.husnitalip.rekodauto.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.DueProgress
import com.husnitalip.rekodauto.ui.components.EmptyState
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.ProBadge
import com.husnitalip.rekodauto.ui.components.RecordRow
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.ui.components.StatTile
import com.husnitalip.rekodauto.ui.components.StatusPill
import com.husnitalip.rekodauto.ui.components.color
import com.husnitalip.rekodauto.ui.theme.Amber
import com.husnitalip.rekodauto.ui.theme.LocalExtras
import com.husnitalip.rekodauto.util.Fmt
import com.husnitalip.rekodauto.util.toIntSafe

@Composable
fun HomeScreen(
    onAddRecord: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onAddVehicle: () -> Unit,
    onManageVehicles: () -> Unit,
    onOpenReminders: () -> Unit,
    onSeeAll: () -> Unit,
    onPaywall: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var showOdo by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (ui.vehicle != null) ExtendedFloatingActionButton(
                onClick = onAddRecord,
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add service") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad).windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("RekodAuto", style = MaterialTheme.typography.headlineMedium)
                        Text("Your car's service logbook", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (ui.isPro) ProBadge() else TextButton(onClick = onPaywall) { Text("Go Pro") }
                    IconButton(onClick = onManageVehicles) { Icon(Icons.Rounded.Garage, "Garage") }
                }
            }

            val vehicle = ui.vehicle
            if (ui.loaded && vehicle == null) {
                item {
                    EmptyState(
                        Icons.Rounded.DirectionsCar, "Welcome to RekodAuto",
                        "Add your car to start logging services, costs, workshops and upcoming maintenance.",
                    ) { Button(onClick = onAddVehicle) { Text("Add your car") } }
                }
                return@LazyColumn
            }
            if (vehicle == null) return@LazyColumn

            if (ui.vehicles.size > 1) item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.vehicles.forEach { v ->
                        FilterChip(
                            selected = v.id == vehicle.id, onClick = { vm.select(v.id) },
                            label = { Text(v.displayName) },
                            leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(v.colorArgb))) },
                        )
                    }
                }
            }

            item { HeroCard(vehicle, onUpdateOdo = { showOdo = true }) }

            item {
                val next = ui.next
                AppCard(onClick = onOpenReminders) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(
                            next?.let { ServiceCategory.of(it.reminder.category).icon } ?: Icons.Rounded.EventAvailable,
                            tint = next?.state?.color() ?: MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("NEXT SERVICE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(next?.reminder?.title ?: "Nothing scheduled", style = MaterialTheme.typography.titleMedium)
                        }
                        if (next != null) StatusPill(next.state)
                    }
                    if (next != null) {
                        Spacer(Modifier.height(14.dp))
                        DueProgress(next.progress, next.state)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            listOfNotNull(
                                next.kmLeft?.let { Fmt.kmPhrase(it) },
                                next.daysLeft?.let { Fmt.daysPhrase(it) },
                                next.reminder.dueOdometer?.let { "at ${Fmt.km(it)}" },
                                next.reminder.dueDate?.let { "on ${Fmt.date(it)}" },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text("Log a service and RekodAuto will remind you when the next one is due.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("This year", Fmt.rmShort(ui.yearSpend), Modifier.weight(1f), accent = MaterialTheme.colorScheme.primary)
                    StatTile("All time", Fmt.rmShort(ui.totalSpend), Modifier.weight(1f))
                    StatTile("Services", ui.recordCount.toString(), Modifier.weight(1f))
                }
            }

            item { SectionHeader("Recent services", if (ui.recent.isNotEmpty()) "See all" else null, onSeeAll) }
            if (ui.recent.isEmpty()) item {
                AppCard {
                    Text("No services logged yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap “Add service” to record your first service — odometer, workshop, items and price.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(ui.recent, key = { it.record.id }) { RecordRow(it) { onOpenRecord(it.record.id) } }
        }
    }

    if (showOdo && ui.vehicle != null) {
        var text by remember { mutableStateOf(ui.vehicle!!.currentOdometer.toString()) }
        AlertDialog(
            onDismissRequest = { showOdo = false },
            title = { Text("Update odometer") },
            text = {
                OutlinedTextField(
                    value = text, onValueChange = { text = it.filter(Char::isDigit) },
                    label = { Text("Current reading (km)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(onClick = { text.toIntSafe()?.let(vm::updateOdometer); showOdo = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showOdo = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun HeroCard(v: Vehicle, onUpdateOdo: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(LocalExtras.current.hero).padding(22.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(v.colorArgb)))
                Spacer(Modifier.width(8.dp))
                Text(v.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
                if (v.plateNumber.isNotBlank()) Text(
                    v.plateNumber.uppercase(), color = Color(0xFF111111), fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(MaterialTheme.shapes.small).background(Color.White).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (v.subtitle.isNotBlank()) Text(v.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, null, tint = Amber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ODOMETER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Fmt.num(v.currentOdometer), style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(" km", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 6.dp))
                    }
                }
                Row(
                    Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onUpdateOdo)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
