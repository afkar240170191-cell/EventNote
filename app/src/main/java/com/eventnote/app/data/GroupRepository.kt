package com.eventnote.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class GroupRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val groupsRef = firestore.collection("groups")
    private val membersRef = firestore.collection("group_members")
    private val eventsRef = firestore.collection("group_events")

    fun observeUserGroups(uid: String): Flow<List<GroupItem>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = membersRef.whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val groupIds = snapshot.documents.mapNotNull { it.getString("groupId") }.distinct()
                if (groupIds.isEmpty()) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                // Firestore whereIn maksimal 10-30 item; ambil per batch 10 agar aman
                val chunks = groupIds.chunked(10)
                val collected = mutableListOf<GroupItem>()
                var remaining = chunks.size
                chunks.forEach { chunk ->
                    groupsRef.whereIn("id", chunk).get()
                        .addOnSuccessListener { groupSnap ->
                            collected += groupSnap.documents.mapNotNull { it.toObject(GroupItem::class.java) }
                        }
                        .addOnCompleteListener {
                            remaining--
                            if (remaining == 0) {
                                trySend(collected.sortedByDescending { it.createdAt })
                            }
                        }
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createGroup(
        name: String,
        description: String,
        uid: String,
        userName: String,
        userEmail: String
    ): Result<GroupItem> = runCatching {
        val doc = groupsRef.document()
        val now = System.currentTimeMillis()
        val group = GroupItem(
            id = doc.id,
            name = name.trim(),
            description = description.trim(),
            inviteCode = generateInviteCode(),
            createdBy = uid,
            createdAt = now
        )
        doc.set(group).await()

        val memberDocId = "${group.id}_$uid"
        val member = GroupMember(
            id = memberDocId,
            groupId = group.id,
            userId = uid,
            userName = userName,
            userEmail = userEmail,
            role = GroupMember.ROLE_ADMIN,
            joinedAt = now
        )
        membersRef.document(memberDocId).set(member).await()
        group
    }

    suspend fun joinGroupByCode(
        inviteCode: String,
        uid: String,
        userName: String,
        userEmail: String
    ): Result<GroupItem> = runCatching {
        val code = inviteCode.trim().uppercase()
        val snap = groupsRef.whereEqualTo("inviteCode", code).limit(1).get().await()
        val group = snap.documents.firstOrNull()?.toObject(GroupItem::class.java)
            ?: throw IllegalArgumentException("Kode undangan tidak ditemukan.")

        val memberDocId = "${group.id}_$uid"
        val existing = membersRef.document(memberDocId).get().await()
        if (!existing.exists()) {
            val member = GroupMember(
                id = memberDocId,
                groupId = group.id,
                userId = uid,
                userName = userName,
                userEmail = userEmail,
                role = GroupMember.ROLE_MEMBER,
                joinedAt = System.currentTimeMillis()
            )
            membersRef.document(memberDocId).set(member).await()
        }
        group
    }

    fun observeGroupMembers(groupId: String): Flow<List<GroupMember>> = callbackFlow {
        val listener = membersRef.whereEqualTo("groupId", groupId)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(GroupMember::class.java) }
                    .orEmpty()
                    .sortedBy { it.joinedAt }
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeGroupEvents(groupId: String): Flow<List<GroupEvent>> = callbackFlow {
        val listener = eventsRef.whereEqualTo("groupId", groupId)
            .orderBy("dateTimeMillis", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(GroupEvent::class.java) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createGroupEvent(
        groupId: String,
        title: String,
        description: String,
        location: String,
        dateTimeMillis: Long,
        uid: String,
        userName: String
    ): Result<GroupEvent> = runCatching {
        val doc = eventsRef.document()
        val event = GroupEvent(
            id = doc.id,
            groupId = groupId,
            title = title.trim(),
            description = description.trim(),
            location = location.trim(),
            dateTimeMillis = dateTimeMillis,
            createdBy = uid,
            createdByName = userName,
            status = GroupEvent.STATUS_ACTIVE,
            updatedAt = System.currentTimeMillis()
        )
        doc.set(event).await()
        event
    }

    suspend fun updateGroupEvent(
        eventId: String,
        title: String,
        description: String,
        location: String,
        dateTimeMillis: Long
    ): Result<Unit> = runCatching {
        eventsRef.document(eventId).update(
            mapOf(
                "title" to title.trim(),
                "description" to description.trim(),
                "location" to location.trim(),
                "dateTimeMillis" to dateTimeMillis,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    suspend fun cancelGroupEvent(eventId: String): Result<Unit> = runCatching {
        eventsRef.document(eventId).update(
            mapOf(
                "status" to GroupEvent.STATUS_CANCELLED,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return (1..6).map { chars[random.nextInt(chars.length)] }.joinToString("")
    }
}
