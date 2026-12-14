package com.husnitalip.rekodauto.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val make: String = "",
    val model: String = "",
    val year: Int? = null,
    val plateNumber: String = "",
    val fuelType: String = "Petrol",
    val currentOdometer: Int = 0,
    val odometerUpdatedAt: Long = System.currentTimeMillis(),
    val colorArgb: Long = 0xFFF5B13D,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val displayName: String get() = nickname.ifBlank { listOf(make, model).filter { it.isNotBlank() }.joinToString(" ") }
    val subtitle: String
        get() = listOfNotNull(
            listOf(make, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null },
            year?.toString(),
            plateNumber.ifBlank { null },
        ).joinToString(" · ")
}

@Entity(
    tableName = "service_records",
    foreignKeys = [ForeignKey(
        entity = Vehicle::class, parentColumns = ["id"], childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("vehicleId"), Index("date")],
)
data class ServiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    /** Epoch day (LocalDate.toEpochDay). */
    val date: Long,
    val odometer: Int,
    val title: String,
    /** Comma separated [com.husnitalip.rekodauto.domain.ServiceCategory] names. */
    val categories: String = "",
    val workshopName: String = "",
    val workshopAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val totalCost: Double = 0.0,
    val notes: String = "",
    /** Absolute path to a receipt photo inside app storage (Pro). */
    val receiptPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "service_items",
    foreignKeys = [ForeignKey(
        entity = ServiceRecord::class, parentColumns = ["id"], childColumns = ["recordId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("recordId")],
)
data class ServiceItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recordId: Long,
    val name: String,
    val price: Double,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [ForeignKey(
        entity = Vehicle::class, parentColumns = ["id"], childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("vehicleId")],
)
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val title: String,
    val category: String,
    /** Epoch day the service is due (optional). */
    val dueDate: Long? = null,
    /** Odometer reading the service is due at (optional). */
    val dueOdometer: Int? = null,
    /** Odometer when the last matching service was done — used for progress. */
    val baseOdometer: Int? = null,
    /** Epoch day when the reminder was created / last done — used for progress. */
    val baseDate: Long? = null,
    val notes: String = "",
    val isDone: Boolean = false,
    val lastNotifiedDay: Long? = null,
)

data class RecordWithItems(
    @androidx.room.Embedded val record: ServiceRecord,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "recordId")
    val items: List<ServiceItem>,
)
