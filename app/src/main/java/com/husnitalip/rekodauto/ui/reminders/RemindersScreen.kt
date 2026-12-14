package com.husnitalip.rekodauto.ui.reminders

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.data.db.Reminder
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.DueState
import com.husnitalip.rekodauto.domain.ReminderStatus
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.DueProgress
import com.husnitalip.rekodauto.ui.components.EmptyState
import com.husnitalip.rekodauto.ui.components.IconBadge
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.ui.components.StatusPill
import com.husnitalip.rekodauto.ui.components.color
import com.husnitalip.rekodauto.util.Fmt
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

data class RemindersUi(val loaded: Boolean = false, val vehicle: Vehicle? = null, val active: List<ReminderStatus> = emptyList(), val done: List<ReminderStatus> = emptyList())

@HiltViewModel
class RemindersViewModel @Inject constructor(private val repo: GarageRepository) : ViewModel() {
    private val vehicle = repo.currentVehicle
    val ui = combine(vehicle, repo.remindersFor(vehicle)) { v, list ->
        val st = list.map { ReminderStatus.of(it, v?.currentOdometer ?: 0) }
        RemindersUi(
            true, v,
            st.filter { it.state != DueState.DONE }.sortedWith(compareBy({ it.state.ordinal }, { it.daysLeft ?: Long.MAX_VALUE })),
            st.filter { it.state == DueState.DONE },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUi())

    fun save(r: Reminder) = viewModelScope.launch { repo.saveReminder(r) }
    fun markDone(r: Reminder) = viewModelScope.launch { repo.saveReminder(r.copy(isDone = true)) }
    fun delete(r: Reminder) = viewModelScope.launch { repo.deleteReminder(r.id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(onLogService: (String) -> Unit, vm: RemindersViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var showDone by remember { mutableStateOf(false) }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Upcoming service") }) },
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            val v = ui.vehicle
            if (v != null) FloatingActionButton(
                onClick = { editing = Reminder(vehicleId = v.id, title = "", category = ServiceCategory.GENERAL.name, baseDate = LocalDate.now().toEpochDay(), baseOdometer = v.currentOdometer) },
                containerColor = MaterialTheme.colorScheme.primary, shape = CircleShape,
            ) { Icon(Icons.Rounded.Add, "Add reminder") }
        },
    ) { pad ->
        if (!ui.loaded) return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ui.active.isEmpty()) item {
                EmptyState(
                    Icons.Rounded.NotificationsActive, "No upcoming service",
                    "Reminders are created automatically when you log a service. You can also add road tax, insurance or PUSPAKOM dates.",
                )
            }
            items(ui.active, key = { it.reminder.id }) { s ->
                ReminderCard(s, onEdit = { editing = s.reminder }, onDone = { vm.markDone(s.reminder) },
                    onLog = { onLogService(s.reminder.category) }, onDelete = { vm.delete(s.reminder) })
            }
            if (ui.done.isNotEmpty()) {
                item { SectionHeader("Completed (${ui.done.size})", if (showDone) "Hide" else "Show") { showDone = !showDone } }
                if (showDone) items(ui.done, key = { it.reminder.id }) { s ->
                    ReminderCard(s, onEdit = { editing = s.reminder }, onDone = null, onLog = null, onDelete = { vm.delete(s.reminder) })
                }
            }
        }
    }

    editing?.let { r ->
        ReminderSheet(r, ui.vehicle?.currentOdometer ?: 0, onDismiss = { editing = null }) { vm.save(it); editing = null }
    }
}

@Composable
private fun ReminderCard(s: ReminderStatus, onEdit: () -> Unit, onDone: (() -> Unit)?, onLog: (() -> Unit)?, onDelete: () -> Unit) {
    val r = s.reminder
    val cat = ServiceCategory.of(r.category)
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(cat.icon, tint = s.state.color())
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.titleMedium)
                Text(cat.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(s.state)
        }
        if (s.state != DueState.DONE) {
            Spacer(Modifier.height(14.dp))
            DueProgress(s.progress, s.state)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            listOfNotNull(
                r.dueOdometer?.let { "At ${Fmt.km(it)}" + (s.kmLeft?.takeIf { s.state != DueState.DONE }?.let { k -> " (${Fmt.kmPhrase(k)})" } ?: "") },
                r.dueDate?.let { "On ${Fmt.date(it)}" + (s.daysLeft?.takeIf { s.state != DueState.DONE }?.let { d -> " (${Fmt.daysPhrase(d)})" } ?: "") },
            ).joinToString("\n").ifBlank { "No due date set" },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (r.notes.isNotBlank()) Text(r.notes, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            onDone?.let { TextButton(onClick = it) { Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(4.dp)); Text("Done") } }
            onLog?.let { TextButton(onClick = it) { Text("Log service") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderSheet(initial: Reminder, currentOdo: Int, onDismiss: () -> Unit, onSave: (Reminder) -> Unit) {
    var r by remember { mutableStateOf(initial) }
    var odoText by remember { mutableStateOf(initial.dueOdometer?.toString() ?: "") }
    var pickDate by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val presets = listOf(ServiceCategory.GENERAL, ServiceCategory.ROAD_TAX, ServiceCategory.INSURANCE, ServiceCategory.INSPECTION,
        ServiceCategory.TYRES, ServiceCategory.BATTERY, ServiceCategory.TRANSMISSION, ServiceCategory.BRAKES)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (initial.id == 0L) "New reminder" else "Edit reminder", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { c ->
                    FilterChip(
                        selected = r.category == c.name,
                        onClick = {
                            val autoTitle = r.title.isBlank() || presets.any { p -> r.title == p.label }
                            r = r.copy(category = c.name, title = if (autoTitle) c.label else r.title)
                        },
                        label = { Text(c.label) }, leadingIcon = { Icon(c.icon, null, Modifier.size(18.dp)) },
                    )
                }
            }
            OutlinedTextField(r.title, { r = r.copy(title = it) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Rounded.CalendarMonth, null); Spacer(Modifier.width(8.dp))
                Text(r.dueDate?.let { "Due on ${Fmt.date(it)}" } ?: "Set due date (optional)")
            }
            OutlinedTextField(
                odoText, { odoText = it.filter(Char::isDigit) }, label = { Text("Due at odometer (km, optional)") },
                supportingText = { Text("Current: ${Fmt.km(currentOdo)}") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            OutlinedTextField(r.notes, { r = r.copy(notes = it) }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    val odo = odoText.toIntOrNull()
                    when {
                        r.title.isBlank() -> error = "Enter a title"
                        r.dueDate == null && odo == null -> error = "Set a due date, an odometer reading, or both"
                        else -> onSave(r.copy(dueOdometer = odo, isDone = false, lastNotifiedDay = null))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save reminder") }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (r.dueDate?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().plusMonths(6))
                .atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { r = r.copy(dueDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()) }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { r = r.copy(dueDate = null); pickDate = false }) { Text("Clear") } },
        ) { DatePicker(state) }
    }
}
