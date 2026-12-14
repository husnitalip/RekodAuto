package com.husnitalip.rekodauto.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt")
    suspend fun getAll(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observe(id: Long): Flow<Vehicle?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun get(id: Long): Vehicle?

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(vehicle: Vehicle): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Vehicle>)

    @Query("UPDATE vehicles SET currentOdometer = :odo, odometerUpdatedAt = :at WHERE id = :id")
    suspend fun updateOdometer(id: Long, odo: Int, at: Long = System.currentTimeMillis())

    @Delete
    suspend fun delete(vehicle: Vehicle)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()
}

@Dao
interface ServiceDao {
    @Transaction
    @Query("SELECT * FROM service_records WHERE vehicleId = :vehicleId ORDER BY date DESC, odometer DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<RecordWithItems>>

    @Transaction
    @Query("SELECT * FROM service_records WHERE vehicleId = :vehicleId ORDER BY date DESC, odometer DESC")
    suspend fun getForVehicle(vehicleId: Long): List<RecordWithItems>

    @Transaction
    @Query("SELECT * FROM service_records WHERE id = :id")
    fun observe(id: Long): Flow<RecordWithItems?>

    @Transaction
    @Query("SELECT * FROM service_records WHERE id = :id")
    suspend fun get(id: Long): RecordWithItems?

    @Query("SELECT * FROM service_records")
    suspend fun getAllRecords(): List<ServiceRecord>

    @Query("SELECT * FROM service_items")
    suspend fun getAllItems(): List<ServiceItem>

    @Query("SELECT DISTINCT workshopName FROM service_records WHERE workshopName != '' ORDER BY createdAt DESC LIMIT 20")
    fun observeWorkshopNames(): Flow<List<String>>

    @Query("SELECT * FROM service_records WHERE workshopName = :name ORDER BY createdAt DESC LIMIT 1")
    suspend fun lastAtWorkshop(name: String): ServiceRecord?

    @Upsert
    suspend fun upsert(record: ServiceRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(list: List<ServiceRecord>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(list: List<ServiceItem>)

    @Query("DELETE FROM service_items WHERE recordId = :recordId")
    suspend fun deleteItemsFor(recordId: Long)

    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM service_records")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId ORDER BY isDone, COALESCE(dueDate, 999999999)")
    fun observeForVehicle(vehicleId: Long): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE isDone = 0")
    suspend fun getActive(): List<Reminder>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<Reminder>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun get(id: Long): Reminder?

    @Query("SELECT * FROM reminders WHERE vehicleId = :vehicleId AND category = :category AND isDone = 0")
    suspend fun activeFor(vehicleId: Long, category: String): List<Reminder>

    @Upsert
    suspend fun upsert(reminder: Reminder): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<Reminder>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}
