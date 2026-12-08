package com.eventnote.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Data utama aplikasi: satu acara/agenda milik seorang pengguna. */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val description: String,
    val category: String,
    val location: String,
    /** Waktu acara dalam epoch millis. */
    val dateTime: Long,
    val reminder: Boolean,
    val priority: String = PRIORITY_MEDIUM,
    val status: String = STATUS_UPCOMING,
    /** Menit sebelum acara untuk pengingat: 0, 15, 30, 60, 1440. */
    val reminderMinutes: Int = 15
) {
    companion object {
        const val PRIORITY_HIGH = "Tinggi"
        const val PRIORITY_MEDIUM = "Sedang"
        const val PRIORITY_LOW = "Rendah"

        const val STATUS_UPCOMING = "UPCOMING"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_MISSED = "MISSED"
    }
}
