package com.example.expensetrackerandroidapp.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ExpenseCategory(val id: String = UUID.randomUUID().toString(), val name: String, val type: TransactionType)

object CategoryRepository {
    private const val PREFS = "expense_tracker_categories"
    private const val KEY = "items"
    private lateinit var appContext: Context
    private val defaults = listOf(
        ExpenseCategory(name = "Food & Grocery", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Transport", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Shopping", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Bills", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Health", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Entertainment", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Other", type = TransactionType.EXPENSE),
        ExpenseCategory(name = "Salary", type = TransactionType.INCOME),
        ExpenseCategory(name = "Business", type = TransactionType.INCOME),
        ExpenseCategory(name = "Other Income", type = TransactionType.INCOME)
    )
    private val _categories = MutableStateFlow(defaults)
    val categories: StateFlow<List<ExpenseCategory>> = _categories

    fun initialize(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val raw = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        _categories.value = if (raw.isNullOrBlank()) defaults else decode(raw)
        persist()
    }

    fun forType(type: TransactionType): List<String> = _categories.value.filter { it.type == type }.map { it.name }

    @Synchronized fun add(name: String, type: TransactionType): Boolean {
        val clean = name.trim()
        if (clean.isBlank() || _categories.value.any { it.type == type && it.name.equals(clean, true) }) return false
        _categories.value = _categories.value + ExpenseCategory(name = clean, type = type)
        persist()
        return true
    }

    @Synchronized fun update(id: String, name: String): Boolean {
        val clean = name.trim()
        val old = _categories.value.firstOrNull { it.id == id } ?: return false
        if (clean.isBlank() || _categories.value.any { it.id != id && it.type == old.type && it.name.equals(clean, true) }) return false
        _categories.value = _categories.value.map { if (it.id == id) it.copy(name = clean) else it }
        persist()
        return true
    }

    @Synchronized fun delete(id: String) {
        _categories.value = _categories.value.filterNot { it.id == id }
        persist()
    }

    private fun persist() {
        if (!::appContext.isInitialized) return
        val array = JSONArray()
        _categories.value.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("name", item.name).put("type", item.type.name))
        }
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun decode(raw: String): List<ExpenseCategory> = runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            ExpenseCategory(o.optString("id", UUID.randomUUID().toString()), o.optString("name"), TransactionType.valueOf(o.optString("type")))
        }.filter { it.name.isNotBlank() }
    }.getOrDefault(defaults)
}
