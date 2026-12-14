package com.husnitalip.rekodauto.ui.record

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.ui.LocalMonetization
import com.husnitalip.rekodauto.ui.components.AppCard
import com.husnitalip.rekodauto.ui.components.ProBadge
import com.husnitalip.rekodauto.ui.components.SectionHeader
import com.husnitalip.rekodauto.util.Fmt
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEditScreen(onDone: () -> Unit, onPaywall: () -> Unit, vm: RecordEditViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    val isPro by vm.isPro.collectAsStateWithLifecycle()
    val workshops by vm.workshops.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ads = LocalMonetization.current.ads
    val activity = androidx.activity.compose.LocalActivity.current
    var showDate by remember { mutableStateOf(false) }

    val locationPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) vm.useCurrentLocation()
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(vm::attachReceipt)
    }

    fun save() = vm.save { showAd ->
        if (showAd) activity?.let(ads::showInterstitial)
        onDone()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (f.isNew) "Add service" else "Edit service") },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = { TextButton(onClick = ::save) { Text("Save") } },
            )
        },
    ) { pad ->
        if (!f.loaded) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader("What was done")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                ServiceCategory.entries.forEach { c ->
                    FilterChip(
                        selected = c in f.categories, onClick = { vm.toggleCategory(c) },
                        label = { Text(c.label) }, leadingIcon = { Icon(c.icon, null, Modifier.size(18.dp)) },
                    )
                }
            }
            OutlinedTextField(
                value = f.title, onValueChange = { vm.edit { copy(title = it) } },
                label = { Text("Title (optional)") }, placeholder = { Text("e.g. 40,000 km major service") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            SectionHeader("When")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, null); Spacer(Modifier.width(8.dp)); Text(Fmt.date(f.date))
                }
                OutlinedTextField(
                    value = f.odometer, onValueChange = { v -> vm.edit { copy(odometer = v.filter(Char::isDigit)) } },
                    label = { Text("Odometer (km)") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            SectionHeader("Where")
            if (workshops.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                workshops.take(6).forEach { w ->
                    AssistChip(onClick = { vm.pickWorkshop(w) }, label = { Text(w) },
                        leadingIcon = { Icon(Icons.Rounded.Store, null, Modifier.size(18.dp)) })
                }
            }
            OutlinedTextField(
                value = f.workshopName, onValueChange = { vm.edit { copy(workshopName = it) } },
                label = { Text("Workshop / service centre") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = f.workshopAddress, onValueChange = { vm.edit { copy(workshopAddress = it, lat = null, lng = null) } },
                label = { Text("Location") }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 3,
                trailingIcon = {
                    if (f.locating) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else IconButton(onClick = {
                        locationPerm.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }) { Icon(Icons.Rounded.MyLocation, "Use current location") }
                },
                supportingText = { Text(if (f.lat != null) "Pinned to GPS location" else "Tap the target icon to use your current location") },
            )

            SectionHeader("Cost")
            f.items.forEachIndexed { idx, item ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = item.name, onValueChange = { v -> vm.edit { copy(items = items.toMutableList().also { it[idx] = item.copy(name = v) }) } },
                        label = { Text("Item / part") }, singleLine = true, modifier = Modifier.weight(1.6f),
                    )
                    OutlinedTextField(
                        value = item.price,
                        onValueChange = { v -> vm.edit { copy(items = items.toMutableList().also { it[idx] = item.copy(price = v.filter { c -> c.isDigit() || c == '.' }) }) } },
                        label = { Text("RM") }, singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    IconButton(onClick = { vm.edit { copy(items = items.filterIndexed { i, _ -> i != idx }) } }) {
                        Icon(Icons.Rounded.Close, "Remove")
                    }
                }
            }
            TextButton(onClick = { vm.edit { copy(items = items + ItemDraft()) } }) {
                Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add item (oil, filter, labour…)")
            }
            if (f.items.none { it.price.isNotBlank() }) {
                OutlinedTextField(
                    value = f.manualTotal, onValueChange = { v -> vm.edit { copy(manualTotal = v.filter { c -> c.isDigit() || c == '.' }) } },
                    label = { Text("Total price (RM)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            } else {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Total", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(Fmt.rm(f.total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            SectionHeader("Receipt & notes")
            if (f.receiptPath != null) {
                AppCard {
                    AsyncImage(
                        model = File(f.receiptPath!!), contentDescription = "Receipt",
                        modifier = Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop,
                    )
                    TextButton(onClick = vm::removeReceipt) { Text("Remove photo") }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        if (isPro) photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        else onPaywall()
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Rounded.PhotoCamera, null); Spacer(Modifier.width(8.dp)); Text("Attach receipt photo")
                    if (!isPro) { Spacer(Modifier.width(8.dp)); ProBadge() }
                }
            }
            OutlinedTextField(
                value = f.notes, onValueChange = { vm.edit { copy(notes = it) } },
                label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
            )

            if (f.isNew) {
                SectionHeader("Upcoming service")
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Remind me next time", style = MaterialTheme.typography.titleMedium)
                            Text("Get notified before the next one is due", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = f.remindNext, onCheckedChange = { vm.edit { copy(remindNext = it) } })
                    }
                    AnimatedVisibility(f.remindNext) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                            val options = (f.categories.toList().sortedBy { it.ordinal } + ServiceCategory.GENERAL).distinct()
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                options.forEach { c ->
                                    FilterChip(selected = f.nextCategory == c, onClick = { vm.setNextCategory(c) }, label = { Text(c.label) })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = f.nextKm, onValueChange = { v -> vm.edit { copy(nextKm = v.filter(Char::isDigit)) } },
                                    label = { Text("Every (km)") }, singleLine = true, modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                                OutlinedTextField(
                                    value = f.nextMonths, onValueChange = { v -> vm.edit { copy(nextMonths = v.filter(Char::isDigit)) } },
                                    label = { Text("Every (months)") }, singleLine = true, modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                            }
                            val odo = f.odometer.toIntOrNull()
                            val km = f.nextKm.toIntOrNull()
                            val months = f.nextMonths.toLongOrNull()
                            Text(
                                "Next due " + listOfNotNull(
                                    if (odo != null && km != null) "at ${Fmt.km(odo + km)}" else null,
                                    months?.let { "on ${Fmt.date(f.date.plusMonths(it))}" },
                                ).joinToString(" or ").ifBlank { "—" } + ", whichever comes first",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            f.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = ::save, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Save service") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDate) {
        val today = LocalDate.now()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = f.date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() <= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        vm.edit { copy(date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()) }
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}
