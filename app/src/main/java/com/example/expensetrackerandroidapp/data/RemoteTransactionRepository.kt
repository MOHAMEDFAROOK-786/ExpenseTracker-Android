
package com.example.expensetrackerandroidapp.data

import android.content.Context
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import com.example.expensetrackerandroidapp.data.remote.TransactionRequest
import com.example.expensetrackerandroidapp.data.remote.TransactionResponse
import androidx.compose.ui.platform.LocalContext
import com.example.expensetrackerandroidapp.data.DashboardTransaction
import com.example.expensetrackerandroidapp.data.RemoteTransactionRepository

object RemoteTransactionRepository {



    suspend fun getTransactions(
        context: Context
    ): Result<List<DashboardTransaction>> {
        return try {
            val userId = ProfileRepository.userId.value

            val response = RetrofitClient
                .getApiService(context)
                .getTransactions()

            if (response.isSuccessful) {
                val serverTransactions = response.body() ?: emptyList()

                val dashboardTransactions = serverTransactions.map { transaction ->
                    transaction.toDashboardTransaction()
                }

                if (userId != null) {
                    TransactionRepository.replaceFromServer(
                        userId,
                        dashboardTransactions
                    )
                }

                Result.success(dashboardTransactions)
            } else {
                Result.failure(
                    Exception("Server error: HTTP ${response.code()}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    private fun TransactionResponse.toDashboardTransaction():
            DashboardTransaction {
        return DashboardTransaction(
            id = id.toString(),
            title = title,
            category = category,
            date = transactionDate,
            amount = amount,
            type = when (type.uppercase()) {
                "INCOME" -> TransactionType.INCOME
                else -> TransactionType.EXPENSE
            },
            note = note ?: ""
        )
    }
    suspend fun createTransaction(
        context: Context,
        request: TransactionRequest
    ): Result<TransactionResponse> {
        return try {
            val response = RetrofitClient
                .getApiService(context)
                .createTransaction(request)

            if (response.isSuccessful) {
                val savedTransaction = response.body()

                if (savedTransaction != null) {
                    Result.success(savedTransaction)
                } else {
                    Result.failure(
                        Exception("Server returned an empty response")
                    )
                }
            } else {
                val serverMessage = response.errorBody()?.string()
                Result.failure(
                    Exception(
                        serverMessage ?: "Server error: HTTP ${response.code()}"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    suspend fun deleteTransaction(
        context: Context,
        id: Long
    ): Result<Unit> {
        return try {
            val response = RetrofitClient
                .getApiService(context)
                .deleteTransaction(id)

            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(
                    Exception("Delete failed: HTTP ${response.code()}")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
