package com.example.expensetrackerandroidapp.data


import android.content.Context
import com.example.expensetrackerandroidapp.data.remote.AppNotificationResponse
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object NotificationRepository {

    private lateinit var appContext: Context

    private val _notifications =
        MutableStateFlow<List<AppNotificationResponse>>(emptyList())

    val notifications: StateFlow<List<AppNotificationResponse>> =
        _notifications

    private val _unreadCount = MutableStateFlow(0)

    val unreadCount: StateFlow<Int> = _unreadCount

    fun initialize(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context.applicationContext
        }

        // Clear previous account's notification data.
        _notifications.value = emptyList()
        _unreadCount.value = 0
    }

    suspend fun refresh(): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "NotificationRepository.initialize(context) must be called first"
            }

            val api = RetrofitClient.getApiService(appContext)

            val response = api.getNotifications()

            check(response.isSuccessful) {
                "Unable to load notifications: ${response.code()} " +
                        response.errorBody()?.string().orEmpty()
            }

            _notifications.value = response.body()
                ?: throw IllegalStateException("Empty notifications response")

            refreshUnreadCountInternal()
        }
    }

    suspend fun refreshUnreadCount(): Result<Int> {
        return runCatching {
            refreshUnreadCountInternal()
            _unreadCount.value
        }
    }

    private suspend fun refreshUnreadCountInternal() {
        val response = RetrofitClient
            .getApiService(appContext)
            .getUnreadNotificationCount()

        check(response.isSuccessful) {
            "Unable to load unread count: ${response.code()} " +
                    response.errorBody()?.string().orEmpty()
        }

        _unreadCount.value = response.body()?.toInt()
            ?: throw IllegalStateException("Empty unread count response")
    }

    suspend fun markAsRead(notificationId: Long): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "NotificationRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .markNotificationAsRead(notificationId)

            check(response.isSuccessful) {
                "Unable to mark notification as read: ${response.code()} " +
                        response.errorBody()?.string().orEmpty()
            }

            refresh()
                .getOrThrow()
        }
    }

    suspend fun markAllAsRead(): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "NotificationRepository.initialize(context) must be called first"
            }

            val response = RetrofitClient
                .getApiService(appContext)
                .markAllNotificationsAsRead()

            check(response.isSuccessful) {
                "Unable to mark all notifications as read: ${response.code()} " +
                        response.errorBody()?.string().orEmpty()
            }

            refresh()
                .getOrThrow()
        }
    }

    fun clear() {
        _notifications.value = emptyList()
        _unreadCount.value = 0
    }
}
