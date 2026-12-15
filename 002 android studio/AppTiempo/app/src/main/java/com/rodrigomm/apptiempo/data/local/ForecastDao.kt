package com.rodrigomm.apptiempo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class ForecastDao {

    @Query("SELECT * FROM forecast_day ORDER BY date")
    abstract suspend fun getAll(): List<ForecastDayEntity>

    @Query("DELETE FROM forecast_day")
    abstract suspend fun clear()

    @Insert
    abstract suspend fun insertAll(days: List<ForecastDayEntity>)

    // Borrar e insertar en una sola transacción: nunca queda la tabla a medias.
    @Transaction
    open suspend fun replaceAll(days: List<ForecastDayEntity>) {
        clear()
        insertAll(days)
    }
}