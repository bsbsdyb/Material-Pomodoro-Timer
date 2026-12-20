package com.material.pomodorotimer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Insert
    suspend fun insert(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY endedAt ASC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY endedAt ASC")
    suspend fun getAll(): List<FocusSessionEntity>
}

@Dao
interface CountdownEventDao {
    @Query("SELECT * FROM countdown_events ORDER BY targetEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<CountdownEventEntity>>

    @Insert
    suspend fun insert(event: CountdownEventEntity): Long

    @Update
    suspend fun update(event: CountdownEventEntity)

    @Delete
    suspend fun delete(event: CountdownEventEntity)
}

@Database(
    entities = [FocusSessionEntity::class, CountdownEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun countdownEventDao(): CountdownEventDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "pomodoro.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
