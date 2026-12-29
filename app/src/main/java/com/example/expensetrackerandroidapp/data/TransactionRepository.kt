
package com.example.expensetrackerandroidapp.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores real transactions separately for each authenticated user.
 * Server transactions are cached locally for faster subsequent loading.
 */
object TransactionRepository {

    private const val PREFS = "expense_tracker_local"
    private const val KEY_TRANSACTIONS_PREFIX = "transactions_user_"

    private lateinit var appContext: Context
    private var activeUserId: Long? = null

    private val _transactions =
        MutableStateFlow<List<DashboardTransaction>>(emptyList())

    val transactions: StateFlow<List<DashboardTransaction>> = _transactions

    fun initialize(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context.applicationContext
        }

        activateUser(ProfileRepository.userId.value)
    }

    @Synchronized
    fun activateUser(userId: Long?) {
        activeUserId = userId

        if (!::appContext.isInitialized || userId == null) {
            _transactions.value = emptyList()
            return
        }

        val key = KEY_TRANSACTIONS_PREFIX + userId

        val saved = appContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key, null)

        _transactions.value = if (saved.isNullOrBlank()) {
            emptyList()
        } else {
            decode(saved)
        }
    }

    @Synchronized
    fun replaceFromServer(
        userId: Long,
        transactions: List<DashboardTransaction>
    ) {
        // Do not allow a previous account's delayed response to replace
        // the currently active account's transactions.
        if (activeUserId != userId) return

        _transactions.value = transactions
        persist()
    }

    @Synchronized
    fun delete(id: String) {
        _transactions.value =
            _transactions.value.filterNot { it.id == id }

        persist()
    }

    @Synchronized
    fun add(
        title: String,
        category: String,
        date: String,
        amount: Double,
        type: TransactionType,
        paymentMethod: String,
        note: String
    ) {
        check(::appContext.isInitialized) {
            "TransactionRepository.initialize(context) must be called first"
        }

        check(activeUserId != null) {
            "A logged-in user is required to save transactions"
        }

        val item = DashboardTransaction(
            title = title,
            category = category,
            date = date,
            amount = amount,
            type = type,
            paymentMethod = paymentMethod,
            note = note
        )

        _transactions.value = listOf(item) + _transactions.value
        persist()
    }

    private fun persist() {
        if (!::appContext.isInitialized) return

        val userId = activeUserId ?: return
        val key = KEY_TRANSACTIONS_PREFIX + userId

        val array = JSONArray()

        _transactions.value.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("category", item.category)
                    put("date", item.date)
                    put("amount", item.amount)
                    put("type", item.type.name)
                    put("paymentMethod", item.paymentMethod)
                    put("note", item.note)
                }
            )
        }

        appContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key, array.toString())
            .apply()
    }

    private fun decode(raw: String): List<DashboardTransaction> {
        return runCatching {
            val array = JSONArray(raw)

            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                DashboardTransaction(
                    title = item.optString("title"),
                    category = item.optString("category"),
                    date = item.optString("date"),
                    amount = item.optDouble("amount"),
                    type = TransactionType.valueOf(
                        item.optString("type", "EXPENSE")
                    ),
                    paymentMethod = item.optString("paymentMethod", "Cash"),
                    note = item.optString("note", ""),
                    id = item.optString(
                        "id",
                        java.util.UUID.randomUUID().toString()
                    )
                )
            }
        }.getOrDefault(emptyList())
    }
}
