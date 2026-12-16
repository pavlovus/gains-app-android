package com.pavlovus.gains.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomExerciseEntity::class,
        PlanEntity::class,
        PlanItemEntity::class,
        SessionEntity::class,
        SetEntity::class,
        EventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class GainsDatabase : RoomDatabase() {
    abstract fun exercises(): ExerciseDao
    abstract fun plans(): PlanDao
    abstract fun sessions(): SessionDao
    abstract fun events(): EventDao

    companion object {
        fun create(context: Context): GainsDatabase =
            Room.databaseBuilder(context, GainsDatabase::class.java, "gains.db").build()
    }
}
