package com.husnitalip.rekodauto.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Vehicle::class, ServiceRecord::class, ServiceItem::class, Reminder::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun serviceDao(): ServiceDao
    abstract fun reminderDao(): ReminderDao
}
