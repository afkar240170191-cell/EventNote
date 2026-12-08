package com.eventnote.app.data

/** Data grup kegiatan bersama di Firestore (`groups`). */
data class GroupItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val createdBy: String = "",
    val createdAt: Long = 0L
)

/** Data anggota grup di Firestore (`group_members`). */
data class GroupMember(
    val id: String = "",
    val groupId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val role: String = ROLE_MEMBER,
    val joinedAt: Long = 0L
) {
    companion object {
        const val ROLE_ADMIN = "admin"
        const val ROLE_MEMBER = "member"
    }
}

/** Data jadwal kegiatan bersama di Firestore (`group_events`). */
data class GroupEvent(
    val id: String = "",
    val groupId: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val dateTimeMillis: Long = 0L,
    val createdBy: String = "",
    val createdByName: String = "",
    val status: String = STATUS_ACTIVE,
    val updatedAt: Long = 0L
) {
    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_CANCELLED = "cancelled"
    }
}
