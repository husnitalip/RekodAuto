package com.husnitalip.rekodauto.data.repo

import androidx.room.withTransaction
import com.husnitalip.rekodauto.data.db.AppDatabase
import com.husnitalip.rekodauto.data.db.RecordWithItems
import com.husnitalip.rekodauto.data.db.Reminder
import com.husnitalip.rekodauto.data.db.ServiceItem
import com.husnitalip.rekodauto.data.db.ServiceRecord
import com.husnitalip.rekodauto.data.db.Vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class NextService(val intervalKm: Int?, val intervalMonths: Int?)

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class GarageRepository @Inject constructor(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val vehicles = db.vehicleDao()
    private val services = db.serviceDao()
    private val reminders = db.reminderDao()

    val allVehicles: Flow<List<Vehicle>> = vehicles.observeAll()

    /** The currently selected vehicle, falling back to the first one. */
    val currentVehicle: Flow<Vehicle?> =
        combine(allVehicles, settings.selectedVehicleId) { list, id ->
            list.firstOrNull { it.id == id } ?: list.firstOrNull()
        }.distinctUntilChanged()

    fun recordsFor(vehicle: Flow<Vehicle?>): Flow<List<RecordWithItems>> =
        vehicle.flatMapLatest { v -> if (v == null) flowOf(emptyList()) else services.observeForVehicle(v.id) }

    fun remindersFor(vehicle: Flow<Vehicle?>): Flow<List<Reminder>> =
        vehicle.flatMapLatest { v -> if (v == null) flowOf(emptyList()) else reminders.observeForVehicle(v.id) }

    fun observeRecord(id: Long) = services.observe(id)
    suspend fun getRecord(id: Long) = services.get(id)
    suspend fun getVehicle(id: Long) = vehicles.get(id)
    suspend fun vehicleCount() = vehicles.count()
    suspend fun getAllVehicles() = vehicles.getAll()
    suspend fun recordsForVehicle(id: Long) = services.getForVehicle(id)
    suspend fun getReminder(id: Long) = reminders.get(id)
    suspend fun activeReminders() = reminders.getActive()
    val workshopNames = services.observeWorkshopNames()
    suspend fun lastAtWorkshop(name: String) = services.lastAtWorkshop(name)

    suspend fun saveVehicle(v: Vehicle): Long {
        val id = vehicles.upsert(v)
        val realId = if (v.id == 0L) id else v.id
        settings.selectVehicle(realId)
        return realId
    }

    suspend fun deleteVehicle(v: Vehicle) = vehicles.delete(v)
    suspend fun selectVehicle(id: Long) = settings.selectVehicle(id)
    suspend fun updateOdometer(id: Long, odo: Int) = vehicles.updateOdometer(id, odo)

    /**
     * Saves a service record with its line items. Also bumps the vehicle odometer,
     * completes matching open reminders, and optionally schedules the next service.
     */
    suspend fun saveRecord(
        record: ServiceRecord,
        items: List<ServiceItem>,
        next: NextService?,
        reminderCategory: String?,
    ): Long = db.withTransaction {
        val newId = services.upsert(record)
        val id = if (record.id == 0L) newId else record.id
        services.deleteItemsFor(id)
        services.insertItems(items.filter { it.name.isNotBlank() || it.price > 0 }.map { it.copy(id = 0, recordId = id) })

        val vehicle = vehicles.get(record.vehicleId)
        if (vehicle != null && record.odometer > vehicle.currentOdometer) {
            vehicles.updateOdometer(vehicle.id, record.odometer)
        }

        if (next != null && reminderCategory != null && (next.intervalKm != null || next.intervalMonths != null)) {
            reminders.activeFor(record.vehicleId, reminderCategory).forEach {
                reminders.upsert(it.copy(isDone = true))
            }
            val baseDate = record.date
            reminders.upsert(
                Reminder(
                    vehicleId = record.vehicleId,
                    title = "Next ${com.husnitalip.rekodauto.domain.ServiceCategory.of(reminderCategory).label.lowercase()}",
                    category = reminderCategory,
                    dueOdometer = next.intervalKm?.let { record.odometer + it },
                    dueDate = next.intervalMonths?.let {
                        java.time.LocalDate.ofEpochDay(baseDate).plusMonths(it.toLong()).toEpochDay()
                    },
                    baseOdometer = record.odometer,
                    baseDate = baseDate,
                ),
            )
        }
        id
    }

    suspend fun deleteRecord(id: Long) {
        services.get(id)?.record?.receiptPath?.let { File(it).delete() }
        services.delete(id)
    }

    suspend fun saveReminder(r: Reminder) = reminders.upsert(r)
    suspend fun deleteReminder(id: Long) = reminders.delete(id)

    // ---- Backup support ----
    suspend fun snapshot() = Snapshot(
        vehicles.getAll(), services.getAllRecords(), services.getAllItems(), reminders.getAll(),
    )

    suspend fun restore(s: Snapshot) = db.withTransaction {
        reminders.deleteAll(); services.deleteAll(); vehicles.deleteAll()
        vehicles.insertAll(s.vehicles)
        services.insertRecords(s.records)
        services.insertItems(s.items)
        reminders.insertAll(s.reminders)
    }

    data class Snapshot(
        val vehicles: List<Vehicle>,
        val records: List<ServiceRecord>,
        val items: List<ServiceItem>,
        val reminders: List<Reminder>,
    )
}
