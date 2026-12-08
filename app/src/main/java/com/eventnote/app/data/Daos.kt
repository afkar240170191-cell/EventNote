package com.eventnote.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): User?
}

@Dao
interface EventDao {
    @Query(
        """
        SELECT * FROM events
        WHERE userId = :userId
          AND (:category = '' OR category = :category)
          AND (title LIKE '%' || :query || '%' ESCAPE '\' OR location LIKE '%' || :query || '%' ESCAPE '\')
        ORDER BY dateTime ASC
        """
    )
    fun observe(userId: Long, query: String, category: String): Flow<List<Event>>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<Event?>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Event?

    @Insert
    suspend fun insert(event: Event): Long

    @Update
    suspend fun update(event: Event)

    @Delete
    suspend fun delete(event: Event)

    @Query("SELECT * FROM events WHERE userId = :userId ORDER BY dateTime ASC")
    fun observeAllByUser(userId: Long): Flow<List<Event>>

    @Query(
        """
        SELECT * FROM events
        WHERE userId = :userId
          AND status IN ('COMPLETED', 'MISSED')
          AND (:status = '' OR status = :status)
          AND (title LIKE '%' || :query || '%' ESCAPE '\' OR location LIKE '%' || :query || '%' ESCAPE '\')
        ORDER BY dateTime DESC
        """
    )
    fun observeHistory(userId: Long, query: String, status: String): Flow<List<Event>>

    @Query("UPDATE events SET status = :status WHERE id = :eventId")
    suspend fun updateStatus(eventId: Long, status: String)

    @Query("UPDATE events SET status = 'MISSED' WHERE userId = :userId AND status = 'UPCOMING' AND dateTime < :nowMillis")
    suspend fun markMissedEvents(userId: Long, nowMillis: Long)
}
