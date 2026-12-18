package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {
    @Query("SELECT * FROM listings ORDER BY isUserCreated DESC, createdAt DESC")
    fun observeAllListings(): Flow<List<ListingEntity>>

    @Query("SELECT COUNT(*) FROM listings")
    suspend fun countListings(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ListingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ListingEntity)

    @Query("UPDATE listings SET isSaved = :saved WHERE id = :id")
    suspend fun updateSaved(id: String, saved: Boolean)

    @Query("UPDATE listings SET isSold = :sold WHERE id = :id")
    suspend fun updateSold(id: String, sold: Boolean)

    @Query("DELETE FROM listings WHERE id = :id")
    suspend fun deleteById(id: String)
}
