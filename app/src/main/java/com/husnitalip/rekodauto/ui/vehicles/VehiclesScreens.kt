package com.husnitalip.rekodauto.ui.vehicles

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.ProBadge
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

const val FREE_VEHICLE_LIMIT = 1

@HiltViewModel
class VehiclesViewModel @Inject constructor(private val repo: GarageRepository, billing: BillingManager) : ViewModel() {
    val vehicles = repo.allVehicles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val current = repo.currentVehicle.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val isPro = billing.isPro
    fun select(id: Long) = viewModelScope.launch { repo.selectVehicle(id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(onBack: () -> Unit, onEdit: (Long) -> Unit, onPaywall: () -> Unit, vm: VehiclesViewModel = hiltViewModel()) {
    val list by vm.vehicles.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    val isPro by vm.isPro.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My garage") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (isPro || list.size < FREE_VEHICLE_LIMIT) onEdit(-1) else onPaywall() },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add vehicle"); if (!isPro && list.size >= FREE_VEHICLE_LIMIT) { Spacer(Modifier.width(8.dp)); ProBadge() } },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(20.dp, 8.dp, 20.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(list, key = { it.id }) { v ->
                AppCard(onClick = { vm.select(v.id); onBack() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.DirectionsCar, tint = Color(v.colorArgb))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(listOf(v.subtitle, Fmt.km(v.currentOdometer)).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (current?.id == v.id) Icon(Icons.Rounded.CheckCircle, "Selected", tint = MaterialTheme.colorScheme.primary)
                        IconButton(onClick = { onEdit(v.id) }) { Icon(Icons.Rounded.Edit, "Edit") }
                    }
                }
            }
            if (!isPro) item {
                Text("Free plan includes $FREE_VEHICLE_LIMIT vehicle. Upgrade to Pro for the whole family's cars.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@HiltViewModel
class VehicleEditViewModel @Inject constructor(private val repo: GarageRepository, handle: SavedStateHandle) : ViewModel() {
    private val id = handle.get<Long>("id") ?: -1L
    var vehicle by mutableStateOf<Vehicle?>(null); private set
    var loaded by mutableStateOf(id <= 0); private set
    init { if (id > 0) viewModelScope.launch { vehicle = repo.getVehicle(id); loaded = true } }
    fun save(v: Vehicle, done: () -> Unit) = viewModelScope.launch { repo.saveVehicle(v); done() }
    fun delete(done: () -> Unit) = viewModelScope.launch { vehicle?.let { repo.deleteVehicle(it) }; done() }
}

private val swatches = listOf(0xFFF5B13D, 0xFFEF4444, 0xFF3B82F6, 0xFF10B981, 0xFFA855F7, 0xFFE5E7EB, 0xFF6B7280, 0xFF111827)
private val fuels = listOf("Petrol", "Diesel", "Hybrid", "EV")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VehicleEditScreen(onDone: () -> Unit, vm: VehicleEditViewModel = hiltViewModel()) {
    if (!vm.loaded) return
    val v0 = vm.vehicle
    var nickname by remember { mutableStateOf(v0?.nickname ?: "") }
    var make by remember { mutableStateOf(v0?.make ?: "") }
    var model by remember { mutableStateOf(v0?.model ?: "") }
    var year by remember { mutableStateOf(v0?.year?.toString() ?: "") }
    var plate by remember { mutableStateOf(v0?.plateNumber ?: "") }
    var fuel by remember { mutableStateOf(v0?.fuelType ?: "Petrol") }
    var odo by remember { mutableStateOf(v0?.currentOdometer?.takeIf { it > 0 }?.toString() ?: "") }
    var color by remember { mutableStateOf(v0?.colorArgb ?: swatches.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (v0 == null) "Add vehicle" else "Edit vehicle") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(nickname, { nickname = it }, label = { Text("Nickname (e.g. My Myvi)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(make, { make = it }, label = { Text("Make") }, placeholder = { Text("Perodua") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(model, { model = it }, label = { Text("Model") }, placeholder = { Text("Myvi 1.5 AV") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, label = { Text("Year") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(plate, { plate = it.uppercase() }, label = { Text("Plate no.") }, placeholder = { Text("WXY 1234") }, singleLine = true,
                    modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
            }
            OutlinedTextField(odo, { odo = it.filter(Char::isDigit) }, label = { Text("Current odometer (km)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Text("Fuel", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fuels.forEach { f -> FilterChip(selected = fuel == f, onClick = { fuel = f }, label = { Text(f) }) }
            }
            Text("Colour", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                swatches.forEach { s ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(Color(s))
                            .border(if (s == color) 3.dp else 1.dp, if (s == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { color = s },
                    )
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    if (nickname.isBlank() && make.isBlank() && model.isBlank()) { error = "Give your car a name or make/model"; return@Button }
                    val base = v0 ?: Vehicle(nickname = "")
                    vm.save(
                        base.copy(
                            nickname = nickname.trim(), make = make.trim(), model = model.trim(), year = year.toIntOrNull(),
                            plateNumber = plate.trim(), fuelType = fuel, colorArgb = color,
                            currentOdometer = odo.toIntOrNull() ?: 0,
                            odometerUpdatedAt = if ((odo.toIntOrNull() ?: 0) != base.currentOdometer) System.currentTimeMillis() else base.odometerUpdatedAt,
                        ),
                        onDone,
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Save vehicle") }
            if (v0 != null) TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Delete vehicle", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${v0?.displayName}?") },
        text = { Text("All service records and reminders for this vehicle will be deleted.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(onDone) }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}
