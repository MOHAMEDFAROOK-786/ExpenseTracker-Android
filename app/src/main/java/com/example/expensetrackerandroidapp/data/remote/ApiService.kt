package com.example.expensetrackerandroidapp.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Registration request
data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val password: String
)


// Firebase device token registration
data class FcmTokenRequest(
    val token: String
)

// Registration response from AuthController
data class RegisterResponse(
    val message: String,
    val id: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String
)

// Login request
data class LoginRequest(
    val email: String,
    val password: String
)
// Change password request
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

// Change password response
data class ChangePasswordResponse(
    val message: String
)

// Forgot password request
data class ForgotPasswordRequest(
    val email: String
)

// Verify OTP request
data class VerifyResetOtpRequest(
    val email: String,
    val otp: String
)

// Verify OTP response
data class VerifyResetOtpResponse(
    val resetToken: String
)

// Reset password request
data class ResetPasswordRequest(
    val email: String,
    val resetToken: String,
    val newPassword: String
)

// Reset password response
data class ResetPasswordResponse(
    val message: String
)

// Login response from AuthService
data class AuthResponse(
    val message: String,
    val token: String,
    val tokenType: String,
    val userId: Long,
    val fullName: String,
    val email: String
)

// User profile
data class UserProfileResponse(
    val id: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val upiId: String? = null
)

// Update profile request
data class UpdateProfileRequest(
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val upiId: String? = null

)

// Transaction request
data class TransactionRequest(
    val title: String,
    val amount: Double,
    val category: String,
    val type: String,
    val note: String?,
    val transactionDate: String
)

// Transaction response
data class TransactionResponse(
    val id: Long,
    val title: String,
    val amount: Double,
    val category: String,
    val type: String,
    val note: String?,
    val transactionDate: String
)

// Create settlement request
data class GroupSettlementRequest(
    val receivedByUserId: Long,
    val amount: Double
)

// Settlement response
data class GroupSettlementResponse(
    val id: Long,
    val groupId: Long,
    val paidByUserId: Long,
    val paidByName: String,
    val receivedByUserId: Long,
    val receivedByName: String,
    val amount: Double,
    val status: String,
    val createdAt: String,
    val confirmedAt: String?
)

// Payment reminder response
data class PaymentReminderResponse(
    val message: String
)

// Monthly report
data class MonthlySummaryResponse(
    val year: Int,
    val month: Int,
    val totalIncome: Double,
    val totalExpenses: Double,
    val balance: Double,
    val transactionCount: Long
)

// Category report
data class CategorySummaryResponse(
    val category: String,
    val totalAmount: Double,
    val transactionCount: Long
)



// Create group request
data class GroupCreateRequest(
    val name: String,
    val description: String,
    val memberEmails: List<String>
)

// Group member
data class GroupMemberResponse(
    val userId: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String?,
    val role: String,
    val upiId: String? = null
)
// Member search suggestion
data class MemberSuggestionResponse(
    val userId: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String?
)

// Group response
data class GroupResponse(
    val id: Long,
    val name: String,
    val description: String?,
    val createdBy: Long,
    val createdAt: String,
    val members: List<GroupMemberResponse>
)

// Add member to existing group
data class AddGroupMemberRequest(
    val identifier: String
)

// Create group expense request
data class GroupExpenseCreateRequest(
    val title: String,
    val amount: Double,
    val payerContributions: Map<Long, Double>,
    val participantUserIds: List<Long>,
    val splitMode: String,
    val splitValues: Map<Long, Double>
)

// Individual expense share
data class GroupExpenseShareResponse(
    val userId: Long,
    val fullName: String,
    val shareAmount: Double
)

// Individual payer contribution
data class GroupExpensePaymentResponse(
    val userId: Long,
    val fullName: String,
    val amount: Double
)

// Group expense response

data class GroupExpenseResponse(
    val id: Long,
    val groupId: Long,
    val title: String,
    val amount: Double,
    val paidByUserId: Long,
    val paidByName: String,
    val createdByUserId: Long? = null,
    val splitMode: String,
    val createdAt: String,
    val shares: List<GroupExpenseShareResponse>,
    val payerContributions: List<GroupExpensePaymentResponse> = emptyList()
)


data class GroupInvitationResponse(
    val id: Long,
    val groupId: Long,
    val groupName: String,
    val invitedUserId: Long,
    val invitedUserName: String,
    val invitedById: Long,
    val invitedByName: String,
    val status: String,
    val createdAt: String,
    val respondedAt: String?
)
data class AppNotificationResponse(
    val id: Long,
    val type: String,
    val title: String,
    val message: String,
    val referenceId: Long?,
    val isRead: Boolean,
    val createdAt: String
)

interface ApiService {



    // Authentication
    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<RegisterResponse>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>


    @POST("api/auth/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<ChangePasswordResponse>

    // Forgot password - send OTP
    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): Response<ChangePasswordResponse>

    // Verify reset OTP

    // Register Firebase device token
    @POST("api/notifications/device-token")
    suspend fun registerFcmToken(
        @Body request: FcmTokenRequest
    ): Response<ChangePasswordResponse>

    @POST("api/auth/verify-reset-otp")
    suspend fun verifyResetOtp(
        @Body request: VerifyResetOtpRequest
    ): Response<VerifyResetOtpResponse>

    // Reset password
    @POST("api/auth/reset-password")
    suspend fun resetPassword(
        @Body request: ResetPasswordRequest
    ): Response<ResetPasswordResponse>
    // User profile
    @GET("api/users/me")
    suspend fun getMyProfile(): Response<UserProfileResponse>

    @PUT("api/users/me")
    suspend fun updateMyProfile(
        @Body request: UpdateProfileRequest
    ): Response<UserProfileResponse>

    // Transactions
    @POST("api/transactions")
    suspend fun createTransaction(
        @Body request: TransactionRequest
    ): Response<TransactionResponse>

    // Notification management

    @GET("api/notifications")
    suspend fun getNotifications():
            Response<List<AppNotificationResponse>>

    @GET("api/notifications/unread")
    suspend fun getUnreadNotifications():
            Response<List<AppNotificationResponse>>

    @GET("api/notifications/unread/count")
    suspend fun getUnreadNotificationCount():
            Response<Long>

    @PATCH("api/notifications/{notificationId}/read")
    suspend fun markNotificationAsRead(
        @Path("notificationId") notificationId: Long
    ): Response<Unit>

    @PATCH("api/notifications/read-all")
    suspend fun markAllNotificationsAsRead():
            Response<Unit>

    @GET("api/transactions")
    suspend fun getTransactions(): Response<List<TransactionResponse>>

    @PUT("api/transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: Long,
        @Body request: TransactionRequest
    ): Response<TransactionResponse>

    @DELETE("api/transactions/{id}")
    suspend fun deleteTransaction(
        @Path("id") id: Long
    ): Response<Unit>

    // Reports
    @GET("api/transactions/summary/monthly")
    suspend fun getMonthlySummary(
        @Query("year") year: Int,
        @Query("month") month: Int
    ): Response<MonthlySummaryResponse>

    @GET("api/transactions/summary/categories")
    suspend fun getCategorySummary(
        @Query("year") year: Int,
        @Query("month") month: Int
    ): Response<List<CategorySummaryResponse>>

    // Groups

    @POST("api/groups")
    suspend fun createGroup(
        @Body request: GroupCreateRequest
    ): Response<GroupResponse>

    @GET("api/groups")
    suspend fun getMyGroups(): Response<List<GroupResponse>>

    @GET("api/groups/{groupId}")
    suspend fun getGroupDetails(
        @Path("groupId") groupId: Long
    ): Response<GroupResponse>
    // Search registered members for autocomplete

    @GET("api/groups/{groupId}/member-suggestions")
    suspend fun searchGroupMembers(
        @Path("groupId") groupId: Long,
        @Query("query") query: String
    ): Response<List<MemberSuggestionResponse>>

    // Search registered users before creating a group
    @GET("api/groups/member-suggestions")
    suspend fun searchUsersForGroupCreation(
        @Query("query") query: String
    ): Response<List<MemberSuggestionResponse>>

    // Add member to existing group
    @POST("api/groups/{groupId}/members")
    suspend fun addGroupMember(
        @Path("groupId") groupId: Long,
        @Body request: AddGroupMemberRequest
    ): Response<GroupResponse>

    // Remove member from existing group
    @DELETE("api/groups/{groupId}/members/{userId}")
    suspend fun removeGroupMember(
        @Path("groupId") groupId: Long,
        @Path("userId") userId: Long
    ): Response<Unit>

    // Delete existing group
    @DELETE("api/groups/{groupId}")
    suspend fun deleteGroup(
        @Path("groupId") groupId: Long
    ): Response<Unit>

    // Group expenses

    @POST("api/groups/{groupId}/expenses")
    suspend fun createGroupExpense(
        @Path("groupId") groupId: Long,
        @Body request: GroupExpenseCreateRequest
    ): Response<GroupExpenseResponse>

    @GET("api/groups/{groupId}/expenses")
    suspend fun getGroupExpenses(
        @Path("groupId") groupId: Long
    ): Response<List<GroupExpenseResponse>>

    @DELETE("api/groups/{groupId}/expenses/{expenseId}")
    suspend fun deleteGroupExpense(
        @Path("groupId") groupId: Long,
        @Path("expenseId") expenseId: Long
    ): Response<Unit>


    // Group settlements

    @POST("api/groups/{groupId}/settlements")
    suspend fun createSettlement(
        @Path("groupId") groupId: Long,
        @Body request: GroupSettlementRequest
    ): Response<GroupSettlementResponse>

    @GET("api/groups/{groupId}/settlements")
    suspend fun getGroupSettlements(
        @Path("groupId") groupId: Long
    ): Response<List<GroupSettlementResponse>>

    @POST("api/groups/{groupId}/settlements/{settlementId}/confirm")
    suspend fun confirmSettlement(
        @Path("groupId") groupId: Long,
        @Path("settlementId") settlementId: Long
    ): Response<GroupSettlementResponse>

    @POST("api/groups/{groupId}/settlements/{settlementId}/reject")
    suspend fun rejectSettlement(
        @Path("groupId") groupId: Long,
        @Path("settlementId") settlementId: Long
    ): Response<GroupSettlementResponse>

    @POST("api/groups/{groupId}/settlements/remind/{debtorUserId}")
    suspend fun sendPaymentReminder(
        @Path("groupId") groupId: Long,
        @Path("debtorUserId") debtorUserId: Long
    ): Response<PaymentReminderResponse>

    // Group invitations

    @GET("api/groups/invitations")
    suspend fun getMyInvitations():
            Response<List<GroupInvitationResponse>>

    @GET("api/groups/invitations/sent")
    suspend fun getSentInvitations():
            Response<List<GroupInvitationResponse>>

    @POST("api/groups/invitations/{invitationId}/accept")
    suspend fun acceptGroupInvitation(
        @Path("invitationId") invitationId: Long
    ): Response<GroupInvitationResponse>

    @POST("api/groups/invitations/{invitationId}/decline")
    suspend fun declineGroupInvitation(
        @Path("invitationId") invitationId: Long
    ): Response<GroupInvitationResponse>
}
