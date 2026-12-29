
package com.example.expensetrackerandroidapp.data

import android.content.Context
import com.example.expensetrackerandroidapp.data.remote.GroupSettlementRequest
import com.example.expensetrackerandroidapp.data.remote.GroupSettlementResponse
import com.example.expensetrackerandroidapp.data.remote.PaymentReminderResponse
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient

object GroupSettlementRepository {

    private lateinit var appContext: Context

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    private fun apiService() =
        RetrofitClient.getApiService(appContext)

    suspend fun getSettlements(
        groupId: String
    ): Result<List<GroupSettlementResponse>> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupSettlementRepository is not initialized"
            }

            val response = apiService().getGroupSettlements(
                groupId.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid group ID")
            )

            check(response.isSuccessful) {
                "Unable to load settlements: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty settlements response")
        }
    }

    suspend fun createSettlement(
        groupId: String,
        receivedByUserId: Long,
        amount: Double
    ): Result<GroupSettlementResponse> {
        return runCatching {
            val response = apiService().createSettlement(
                groupId.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid group ID"),
                GroupSettlementRequest(receivedByUserId, amount)
            )

            check(response.isSuccessful) {
                "Unable to create settlement: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty settlement response")
        }
    }

    suspend fun confirmSettlement(
        groupId: String,
        settlementId: Long
    ): Result<GroupSettlementResponse> {
        return runCatching {
            val response = apiService().confirmSettlement(
                groupId.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid group ID"),
                settlementId
            )

            check(response.isSuccessful) {
                "Unable to confirm settlement: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty settlement response")
        }
    }

    suspend fun rejectSettlement(
        groupId: String,
        settlementId: Long
    ): Result<GroupSettlementResponse> {
        return runCatching {
            val response = apiService().rejectSettlement(
                groupId.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid group ID"),
                settlementId
            )

            check(response.isSuccessful) {
                "Unable to reject settlement: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty settlement response")
        }
    }

    suspend fun sendPaymentReminder(
        groupId: String,
        debtorUserId: Long
    ): Result<PaymentReminderResponse> {
        return runCatching {
            val response = apiService().sendPaymentReminder(
                groupId.toLongOrNull()
                    ?: throw IllegalArgumentException("Invalid group ID"),
                debtorUserId
            )

            check(response.isSuccessful) {
                "Unable to send reminder: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            response.body()
                ?: throw IllegalStateException("Empty reminder response")
        }
    }
}
