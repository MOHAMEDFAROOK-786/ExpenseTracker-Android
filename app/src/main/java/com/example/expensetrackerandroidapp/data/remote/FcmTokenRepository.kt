
package com.example.expensetrackerandroidapp.data.remote

import android.content.Context

object FcmTokenRepository {

    suspend fun registerToken(
        context: Context,
        firebaseToken: String
    ): Boolean {

        return try {
            val api = RetrofitClient.getApiService(context)

            val response = api.registerFcmToken(
                FcmTokenRequest(token = firebaseToken)
            )

            response.isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
