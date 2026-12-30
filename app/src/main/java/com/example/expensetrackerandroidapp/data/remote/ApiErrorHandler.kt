package com.example.expensetrackerandroidapp.data.remote


import java.io.IOException
import java.net.SocketTimeoutException
import retrofit2.HttpException

object ApiErrorHandler {

    fun getErrorMessage(exception: Throwable?): String {
        return when (exception) {
            is SocketTimeoutException ->
                "Request timed out. Please try again."

            is IOException ->
                "No internet connection or server unavailable. Please check your network."

            is HttpException ->
                when (exception.code()) {
                    401 -> "Session expired. Please log in again."
                    403 -> "You don't have permission to perform this action."
                    404 -> "Requested information was not found."
                    500 -> "Server error. Please try again later."
                    else -> "Something went wrong. Please try again."
                }

            else ->
                "Something went wrong. Please try again."
        }
    }
}
