package com.husnitalip.rekodauto.ui.record

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.husnitalip.rekodauto.billing.BillingManager
import com.husnitalip.rekodauto.data.db.ServiceItem
import com.husnitalip.rekodauto.data.db.ServiceRecord
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.data.repo.NextService
import com.husnitalip.rekodauto.data.repo.SettingsRepository
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.domain.toCsv
import com.husnitalip.rekodauto.location.LocationHelper
import com.husnitalip.rekodauto.util.toDoubleSafe
import com.husnitalip.rekodauto.util.toIntSafe
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class ItemDraft(val key: Long = System.nanoTime(), val name: String = "", val price: String = "")

data class RecordForm(
    val id: Long = 0,
    val vehicleId: Long = 0,
    val title: String = "",
    val categories: Set<ServiceCategory> = emptySet(),
    val date: LocalDate = LocalDate.now(),
    val odometer: String = "",
    val workshopName: String = "",
    val workshopAddress: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val items: List<ItemDraft> = emptyList(),
    val manualTotal: String = "",
    val notes: String = "",
    val receiptPath: String? = null,
    val remindNext: Boolean = true,
    val nextCategory: ServiceCategory = ServiceCategory.GENERAL,
    val nextKm: String = "10000",
    val nextMonths: String = "6",
    val locating: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
) {
    val isNew get() = id == 0L
    val itemsTotal get() = items.sumOf { it.price.toDoubleSafe() }
    val total get() = if (items.any { it.price.isNotBlank() }) itemsTotal else manualTotal.toDoubleSafe()
}

@HiltViewModel
class RecordEditViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: GarageRepository,
    private val settings: SettingsRepository,
    billing: BillingManager,
    handle: SavedStateHandle,
) : ViewModel() {
    private val editId = handle.get<Long>("id") ?: -1L
    private val presetCategory = handle.get<String>("category")

    val form = MutableStateFlow(RecordForm())
    val isPro = billing.isPro
    val workshops = repo.workshopNames.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (editId > 0) {
                val r = repo.getRecord(editId) ?: return@launch
                val rec = r.record
                form.value = RecordForm(
                    id = rec.id, vehicleId = rec.vehicleId, title = rec.title,
                    categories = ServiceCategory.parse(rec.categories).toSet(),
                    date = LocalDate.ofEpochDay(rec.date), odometer = rec.odometer.toString(),
                    workshopName = rec.workshopName, workshopAddress = rec.workshopAddress,
                    lat = rec.latitude, lng = rec.longitude,
                    items = r.items.map { ItemDraft(it.id, it.name, "%.2f".format(it.price)) },
                    manualTotal = if (r.items.isEmpty()) "%.2f".format(rec.totalCost) else "",
                    notes = rec.notes, receiptPath = rec.receiptPath, remindNext = false, loaded = true,
                )
            } else {
                val v = repo.currentVehicle.first() ?: return@launch
                val preset = presetCategory?.let { ServiceCategory.of(it) }
                form.value = RecordForm(
                    vehicleId = v.id, odometer = v.currentOdometer.takeIf { it > 0 }?.toString() ?: "",
                    categories = setOfNotNull(preset),
                    items = listOf(ItemDraft()), loaded = true,
                ).withNextDefaults(preset ?: ServiceCategory.GENERAL)
            }
        }
    }

    private fun RecordForm.withNextDefaults(c: ServiceCategory) = copy(
        nextCategory = c,
        nextKm = c.defaultKm?.toString() ?: "",
        nextMonths = c.defaultMonths?.toString() ?: "",
    )

    fun edit(block: RecordForm.() -> RecordForm) = form.update { it.block().copy(error = null) }

    fun toggleCategory(c: ServiceCategory) = edit {
        val set = if (c in categories) categories - c else categories + c
        val first = ServiceCategory.entries.firstOrNull { it in set } ?: ServiceCategory.GENERAL
        copy(categories = set).let { if (isNew) it.withNextDefaults(first) else it }
    }

    fun setNextCategory(c: ServiceCategory) = edit { withNextDefaults(c) }

    fun pickWorkshop(name: String) = viewModelScope.launch {
        val last = repo.lastAtWorkshop(name)
        edit { copy(workshopName = name, workshopAddress = last?.workshopAddress ?: workshopAddress, lat = last?.latitude ?: lat, lng = last?.longitude ?: lng) }
    }

    fun useCurrentLocation() = viewModelScope.launch {
        edit { copy(locating = true) }
        val place = runCatching { LocationHelper.currentPlace(context) }.getOrNull()
        form.update {
            if (place == null) it.copy(locating = false, error = "Couldn't get your location. Is GPS on?")
            else it.copy(locating = false, workshopAddress = place.address, lat = place.lat, lng = place.lng)
        }
    }

    fun attachReceipt(uri: Uri) = viewModelScope.launch {
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "receipts").apply { mkdirs() }
                val out = File(dir, "${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
                out
            }.getOrNull()
        }
        if (file != null) edit { copy(receiptPath = file.absolutePath) }
    }

    fun removeReceipt() = edit { copy(receiptPath = null) }

    /** Returns true when the caller should show an interstitial. */
    fun save(onSaved: (showAd: Boolean) -> Unit) = viewModelScope.launch {
        val f = form.value
        val odo = f.odometer.toIntSafe()
        when {
            f.categories.isEmpty() && f.title.isBlank() -> { form.update { it.copy(error = "Pick at least one service type or enter a title") }; return@launch }
            odo == null || odo <= 0 -> { form.update { it.copy(error = "Enter the odometer reading") }; return@launch }
            f.date.isAfter(LocalDate.now()) -> { form.update { it.copy(error = "Service date can't be in the future") }; return@launch }
        }
        val title = f.title.ifBlank {
            val cats = ServiceCategory.entries.filter { it in f.categories }
            if (cats.size <= 2) cats.joinToString(" + ") { it.label } else "${cats.first().label} + ${cats.size - 1} more"
        }
        val record = ServiceRecord(
            id = f.id, vehicleId = f.vehicleId, date = f.date.toEpochDay(), odometer = odo!!, title = title,
            categories = ServiceCategory.entries.filter { it in f.categories }.toCsv(),
            workshopName = f.workshopName.trim(), workshopAddress = f.workshopAddress.trim(),
            latitude = f.lat, longitude = f.lng, totalCost = f.total, notes = f.notes.trim(),
            receiptPath = f.receiptPath,
        )
        val items = f.items.filter { it.name.isNotBlank() || it.price.isNotBlank() }
            .map { ServiceItem(recordId = f.id, name = it.name.trim().ifBlank { "Item" }, price = it.price.toDoubleSafe()) }
        val next = if (f.isNew && f.remindNext) NextService(f.nextKm.toIntSafe(), f.nextMonths.toIntSafe()) else null
        repo.saveRecord(record, items, next, if (next != null) f.nextCategory.name else null)
        val showAd = f.isNew && !isPro.value && settings.registerSaveForAd()
        onSaved(showAd)
    }
}
