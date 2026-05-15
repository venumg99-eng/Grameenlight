package com.example.grameenlight.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.grameenlight.model.Complaint
import com.example.grameenlight.model.Pole
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM poles")
    fun getAllPoles(): Flow<List<Pole>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoles(poles: List<Pole>)

    @Update
    suspend fun updatePole(pole: Pole)

    @Query("SELECT * FROM poles WHERE poleId = :poleId LIMIT 1")
    suspend fun getPoleById(poleId: String): Pole?

    @Query("SELECT * FROM complaints ORDER BY timestamp DESC")
    fun getAllComplaints(): Flow<List<Complaint>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: Complaint)

    @Update
    suspend fun updateComplaint(complaint: Complaint)
}
