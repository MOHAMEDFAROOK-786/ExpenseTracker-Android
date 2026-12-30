
package com.example.expensetrackerandroidapp.data

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import com.example.expensetrackerandroidapp.data.remote.AddGroupMemberRequest
import com.example.expensetrackerandroidapp.data.remote.GroupCreateRequest
import com.example.expensetrackerandroidapp.data.remote.GroupResponse
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import com.example.expensetrackerandroidapp.data.remote.MemberSuggestionResponse
import com.example.expensetrackerandroidapp.data.remote.GroupInvitationResponse

data class GroupMemberInfo(
    val userId: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String?,
    val role: String,
    val upiId: String? = null
) {
    val label: String
        get() = phoneNumber?.takeIf { it.isNotBlank() } ?: email
}

data class ExpenseGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val members: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val createdBy: Long? = null,
    val memberDetails: List<GroupMemberInfo> = emptyList(),
    val currentUserDetails: GroupMemberInfo? = null
)

object GroupRepository {

    private const val PREFS = "expense_tracker_groups"
    private const val KEY_GROUPS = "groups_json"

    private lateinit var appContext: Context

    private val _groups =
        MutableStateFlow<List<ExpenseGroup>>(emptyList())

    val groups: StateFlow<List<ExpenseGroup>> = _groups

    fun initialize(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context.applicationContext
        }

        loadCurrentAccountGroups()
    }

    private fun currentGroupsKey(): String? {
        val userId = ProfileRepository.userId.value ?: return null
        return "${KEY_GROUPS}_$userId"
    }

    @Synchronized
    fun loadCurrentAccountGroups() {
        if (!::appContext.isInitialized) return

        val key = currentGroupsKey()

        if (key == null) {
            _groups.value = emptyList()
            return
        }

        val raw = appContext.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(key, null)

        _groups.value = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            decode(raw)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun refresh(): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .getMyGroups()

            check(response.isSuccessful) {
                "Unable to load groups: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            val serverGroups = response.body()
                ?: throw IllegalStateException("Empty groups response")

            _groups.value = serverGroups.map {
                it.toExpenseGroup()
            }

            persist()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun create(
        name: String,
        description: String,
        members: List<String>
    ): Result<ExpenseGroup> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val request = GroupCreateRequest(
                name = name.trim(),
                description = description.trim(),
                memberEmails = members.map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            )

            val response = RetrofitClient
                .getApiService(appContext)
                .createGroup(request)

            check(response.isSuccessful) {
                "Unable to create group: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            val serverGroup = response.body()
                ?: throw IllegalStateException("Empty group response")

            val newGroup = serverGroup.toExpenseGroup()

            _groups.value = listOf(newGroup) +
                    _groups.value.filterNot { it.id == newGroup.id }

            persist()

            newGroup
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun GroupResponse.toExpenseGroup(): ExpenseGroup {

        val currentUserId = ProfileRepository.userId.value

        // Find the logged-in user's actual details from the backend response.
        val currentMember = members.firstOrNull { member ->
            currentUserId != null && member.userId == currentUserId
        }

        // Keep only other members in the existing member list.
        val otherMembers = members.filter { member ->
            if (currentUserId != null) {
                member.userId != currentUserId
            } else {
                member.role != "OWNER"
            }
        }

        val details = otherMembers.map { member ->
            GroupMemberInfo(
                userId = member.userId,
                fullName = member.fullName,
                email = member.email,
                phoneNumber = member.phoneNumber,
                role = member.role,
                upiId = member.upiId
            )
        }

        val currentUserInfo = currentMember?.let { member ->
            GroupMemberInfo(
                userId = member.userId,
                fullName = member.fullName,
                email = member.email,
                phoneNumber = member.phoneNumber,
                role = member.role,
                upiId = member.upiId
            )
        }

        val timestamp = runCatching {
            Instant.parse(createdAt).toEpochMilli()
        }.getOrElse {
            runCatching {
                LocalDateTime.parse(createdAt)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        }

        return ExpenseGroup(
            id = id.toString(),
            name = name,
            description = description.orEmpty(),
            members = details.map { it.label },
            createdAt = timestamp,
            createdBy = createdBy,
            memberDetails = details,
            currentUserDetails = currentUserInfo
        )
    }

    // Find the backend user ID for a group member.
    fun getMemberUserId(
        groupId: String,
        memberLabel: String
    ): Long? {
        val group = _groups.value.firstOrNull {
            it.id == groupId
        } ?: return null

        return group.memberDetails.firstOrNull {
            it.label == memberLabel || it.fullName == memberLabel
        }?.userId
    }
    fun getMemberInfo(
        groupId: String,
        memberKey: String
    ): GroupMemberInfo? {
        val group = _groups.value.firstOrNull {
            it.id == groupId
        } ?: return null

        return group.memberDetails.firstOrNull {
            it.label == memberKey || it.fullName == memberKey
        }
    }

    fun getMemberPhoneNumber(
        groupId: String,
        memberKey: String
    ): String? {
        return getMemberInfo(groupId, memberKey)
            ?.phoneNumber
            ?.filter { it.isDigit() }
            ?.takeIf { it.length == 12 && it.startsWith("91") }
    }
    fun getMemberDisplayName(
        groupId: String,
        memberKey: String
    ): String {
        if (memberKey == "You") return "You"

        return getMemberInfo(groupId, memberKey)
            ?.fullName
            ?.takeIf { it.isNotBlank() }
            ?: memberKey
    }

    fun getMemberContact(
        groupId: String,
        memberKey: String
    ): String? {
        val member = getMemberInfo(groupId, memberKey) ?: return null

        return member.phoneNumber?.takeIf { it.isNotBlank() }
            ?: member.email.takeIf { it.isNotBlank() }
    }

    // Search registered members for autocomplete suggestions.
    suspend fun searchMembersOnServer(
        groupId: String,
        query: String
    ): Result<List<MemberSuggestionResponse>> {

        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val id = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            if (query.trim().length < 2) {
                return@runCatching emptyList()
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .searchGroupMembers(
                    groupId = id,
                    query = query.trim()
                )

            check(response.isSuccessful) {
                "Unable to search members: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            response.body()
                ?: throw IllegalStateException("Empty member suggestions response")
        }
    }



    suspend fun searchUsersForGroupCreation(
        query: String
    ): Result<List<MemberSuggestionResponse>> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val value = query.trim()

            if (value.length < 2) {
                return@runCatching emptyList()
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .searchUsersForGroupCreation(value)

            check(response.isSuccessful) {
                "Unable to search users: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty user suggestions response")
        }
    }



    // Load invitations received by the currently logged-in user.
    suspend fun getMyInvitationsOnServer():
            Result<List<GroupInvitationResponse>> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .getMyInvitations()

            check(response.isSuccessful) {
                "Unable to load received invitations: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            response.body()
                ?: throw IllegalStateException("Empty invitations response")
        }
    }

    // Load invitations sent by the currently logged-in user.
    suspend fun getSentInvitationsOnServer():
            Result<List<GroupInvitationResponse>> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .getSentInvitations()

            check(response.isSuccessful) {
                "Unable to load sent invitations: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            response.body()
                ?: throw IllegalStateException("Empty sent invitations response")
        }
    }

    // Accept a group invitation.
    suspend fun acceptInvitationOnServer(
        invitationId: Long
    ): Result<GroupInvitationResponse> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .acceptGroupInvitation(invitationId)

            check(response.isSuccessful) {
                "Unable to accept invitation: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            response.body()
                ?: throw IllegalStateException("Empty accept invitation response")
        }
    }

    // Decline a group invitation.
    suspend fun declineInvitationOnServer(
        invitationId: Long
    ): Result<GroupInvitationResponse> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .declineGroupInvitation(invitationId)

            check(response.isSuccessful) {
                "Unable to decline invitation: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            response.body()
                ?: throw IllegalStateException("Empty decline invitation response")
        }
    }

    // Add a registered user to an existing group through the backend.
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun addMemberOnServer(
        groupId: String,
        identifier: String
    ): Result<ExpenseGroup> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val id = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val response = RetrofitClient
                .getApiService(appContext)
                .addGroupMember(
                    id,
                    AddGroupMemberRequest(identifier.trim())
                )

            check(response.isSuccessful) {
                "Unable to add member: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            val serverGroup = response.body()
                ?: throw IllegalStateException("Empty group response")

            val updatedGroup = serverGroup.toExpenseGroup()

            _groups.value = _groups.value.map { group ->
                if (group.id == updatedGroup.id) updatedGroup else group
            }

            persist()
            updatedGroup
        }
    }

    // Remove a member through the backend using their user ID.
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun removeMemberOnServer(
        groupId: String,
        userId: Long
    ): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val id = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val api = RetrofitClient.getApiService(appContext)

            val response = api.removeGroupMember(id, userId)

            check(response.isSuccessful) {
                "Unable to remove member: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            // Reload the group so its member list matches the backend.
            val detailsResponse = api.getGroupDetails(id)

            check(detailsResponse.isSuccessful) {
                "Unable to refresh group: ${detailsResponse.code()} ${
                    detailsResponse.errorBody()?.string().orEmpty()
                }"
            }

            val serverGroup = detailsResponse.body()
                ?: throw IllegalStateException("Empty group details response")

            val updatedGroup = serverGroup.toExpenseGroup()

            _groups.value = _groups.value.map { group ->
                if (group.id == updatedGroup.id) updatedGroup else group
            }

            persist()
        }
    }

    // Delete a group through the backend.
    suspend fun deleteOnServer(
        groupId: String
    ): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupRepository.initialize(context) must be called first"
            }

            val id = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val response = RetrofitClient
                .getApiService(appContext)
                .deleteGroup(id)

            check(response.isSuccessful) {
                "Unable to delete group: ${response.code()} ${
                    response.errorBody()?.string().orEmpty()
                }"
            }

            // Remove the group's expenses from the local dashboard cache.
            GroupExpenseRepository.removeGroupExpenses(groupId)

            // Remove the group locally only after backend deletion succeeds.
            _groups.value = _groups.value.filterNot {
                it.id == groupId
            }

            persist()
        }
    }

    @Synchronized
    fun addMember(groupId: String, identifier: String) {
        val normalized = identifier.trim()

        _groups.value = _groups.value.map { group ->
            if (group.id == groupId &&
                normalized !in group.members
            ) {
                group.copy(members = group.members + normalized)
            } else {
                group
            }
        }

        persist()
    }

    @Synchronized
    fun removeMember(groupId: String, identifier: String) {
        _groups.value = _groups.value.map { group ->
            if (group.id == groupId) {
                group.copy(
                    members = group.members.filterNot {
                        it == identifier
                    },
                    memberDetails = group.memberDetails.filterNot {
                        it.label == identifier
                    }
                )
            } else {
                group
            }
        }

        persist()
    }

    @Synchronized
    fun delete(groupId: String) {
        _groups.value = _groups.value.filterNot {
            it.id == groupId
        }

        persist()
    }

    private fun persist() {
        if (!::appContext.isInitialized) return

        val key = currentGroupsKey() ?: return

        val json = JSONArray()

        _groups.value.forEach { group ->
            val memberDetailsJson = JSONArray()

            group.memberDetails.forEach { member ->
                memberDetailsJson.put(
                    JSONObject().apply {
                        put("userId", member.userId)
                        put("fullName", member.fullName)
                        put("email", member.email)
                        put("phoneNumber", member.phoneNumber ?: "")
                        put("role", member.role)
                        put("upiId", member.upiId ?: "")
                    }
                )
            }

            json.put(
                JSONObject().apply {
                    put("id", group.id)
                    put("name", group.name)
                    put("description", group.description)
                    put("createdAt", group.createdAt)
                    put("createdBy", group.createdBy ?: -1L)
                    put("members", JSONArray(group.members))
                    put("memberDetails", memberDetailsJson)
                }
            )
        }

        appContext.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit {
            putString(key, json.toString())
        }
    }

    private fun decode(raw: String): List<ExpenseGroup> =
        runCatching {
            val array = JSONArray(raw)

            (0 until array.length()).map { index ->
                val obj = array.getJSONObject(index)

                val memberArray =
                    obj.optJSONArray("members") ?: JSONArray()

                val detailsArray =
                    obj.optJSONArray("memberDetails") ?: JSONArray()

                val details = (0 until detailsArray.length()).map {
                    val member = detailsArray.getJSONObject(it)

                    GroupMemberInfo(
                        userId = member.optLong("userId"),
                        fullName = member.optString("fullName"),
                        email = member.optString("email"),
                        phoneNumber = member.optString("phoneNumber")
                            .takeIf { value -> value.isNotBlank() },
                        role = member.optString("role"),
                        upiId = member.optString("upiId")
                            .takeIf { it.isNotBlank() }
                    )
                }

                ExpenseGroup(
                    id = obj.optString(
                        "id",
                        UUID.randomUUID().toString()
                    ),
                    name = obj.optString("name"),
                    description = obj.optString("description"),
                    members = (0 until memberArray.length()).map {
                        memberArray.optString(it)
                    },
                    createdAt = obj.optLong(
                        "createdAt",
                        System.currentTimeMillis()
                    ),
                    createdBy = obj.optLong("createdBy")
                        .takeIf { it > 0L },
                    memberDetails = details
                )
            }
        }.getOrDefault(emptyList())
}
