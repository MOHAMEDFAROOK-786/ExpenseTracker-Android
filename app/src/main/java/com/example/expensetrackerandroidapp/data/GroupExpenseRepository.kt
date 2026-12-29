
package com.example.expensetrackerandroidapp.data

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import com.example.expensetrackerandroidapp.data.remote.GroupExpenseCreateRequest
import com.example.expensetrackerandroidapp.data.remote.GroupExpenseResponse
import com.example.expensetrackerandroidapp.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import com.example.expensetrackerandroidapp.data.remote.GroupSettlementResponse

enum class SplitMode { EQUAL, CUSTOM, PERCENTAGE }

data class GroupExpense(
    val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val title: String,
    val amount: Double,
    val paidBy: String,
    val participants: List<String>,
    val shares: Map<String, Double>,
    val splitMode: SplitMode,
    val createdAt: Long = System.currentTimeMillis(),
    val payerContributions: Map<String, Double> = emptyMap(),
    val createdByUserId: Long? = null
)

data class GroupSettlement(
    val from: String,
    val to: String,
    val amount: Double
)

data class GroupMemberBalance(
    val member: String,
    val totalPaid: Double,
    val totalShare: Double,
    val netBalance: Double
)

object GroupExpenseRepository {

    private const val PREFS = "expense_tracker_group_expenses"
    private const val KEY = "expenses_json"

    private lateinit var appContext: Context

    private val _expenses =
        MutableStateFlow<List<GroupExpense>>(emptyList())

    val expenses: StateFlow<List<GroupExpense>> = _expenses



    fun initialize(context: Context) {
        if (!::appContext.isInitialized) {
            appContext = context.applicationContext
        }

        loadCurrentAccountExpenses()
    }

    private fun currentExpensesKey(): String? {
        val userId = ProfileRepository.userId.value ?: return null
        return "${KEY}_$userId"
    }

    @Synchronized
    fun loadCurrentAccountExpenses() {
        if (!::appContext.isInitialized) return

        val key = currentExpensesKey()

        if (key == null) {
            _expenses.value = emptyList()
            return
        }

        val raw = appContext.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(key, null)

        _expenses.value = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            decode(raw)
        }
    }

    // Load expenses for one group from the backend.
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun refreshFromServer(
        groupId: String
    ): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupExpenseRepository.initialize(context) must be called first"
            }

            val numericGroupId = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val response = RetrofitClient
                .getApiService(appContext)
                .getGroupExpenses(numericGroupId)

            check(response.isSuccessful) {
                "Unable to load group expenses: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            val serverExpenses = response.body()
                ?: throw IllegalStateException("Empty group expenses response")

            val converted = serverExpenses.map {
                it.toLocalExpense(groupId)
            }

            _expenses.value =
                _expenses.value.filterNot { it.groupId == groupId } +
                        converted

            persist()
        }
    }

    // Create an expense on the backend.
    @RequiresApi(Build.VERSION_CODES.O)
    suspend fun createOnServer(
        groupId: String,
        request: GroupExpenseCreateRequest
    ): Result<GroupExpense> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupExpenseRepository.initialize(context) must be called first"
            }

            val numericGroupId = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val response = RetrofitClient
                .getApiService(appContext)
                .createGroupExpense(numericGroupId, request)

            check(response.isSuccessful) {
                "Unable to create group expense: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            val serverExpense = response.body()
                ?: throw IllegalStateException("Empty group expense response")

            val expense = serverExpense.toLocalExpense(groupId)

            _expenses.value = listOf(expense) +
                    _expenses.value.filterNot {
                        it.id == expense.id
                    }

            persist()

            expense
        }
    }

    // Delete an expense from the backend.
    suspend fun deleteFromServer(
        groupId: String,
        expenseId: String
    ): Result<Unit> {
        return runCatching {
            check(::appContext.isInitialized) {
                "GroupExpenseRepository.initialize(context) must be called first"
            }

            val numericGroupId = groupId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid group ID")

            val numericExpenseId = expenseId.toLongOrNull()
                ?: throw IllegalArgumentException("Invalid expense ID")

            val response = RetrofitClient
                .getApiService(appContext)
                .deleteGroupExpense(
                    numericGroupId,
                    numericExpenseId
                )

            check(response.isSuccessful) {
                "Unable to delete group expense: ${response.code()} ${response.errorBody()?.string().orEmpty()}"
            }

            _expenses.value = _expenses.value.filterNot {
                it.id == expenseId && it.groupId == groupId
            }

            persist()
        }
    }

    // Convert a backend expense into the existing screen model.
    @RequiresApi(Build.VERSION_CODES.O)
    private fun GroupExpenseResponse.toLocalExpense(
        localGroupId: String
    ): GroupExpense {

        val currentUserId = ProfileRepository.userId.value

        val group = GroupRepository.groups.value.firstOrNull {
            it.id == localGroupId
        }

        fun displayName(userId: Long, fullName: String): String {
            if (userId == currentUserId) return "You"

            return group?.memberDetails
                ?.firstOrNull { it.userId == userId }
                ?.fullName
                ?.takeIf { it.isNotBlank() }
                ?: fullName
        }

        val shareMap = shares.associate { share ->
            displayName(share.userId, share.fullName) to share.shareAmount
        }

        val paidByDisplayName = displayName(
            paidByUserId,
            paidByName
        )

        val payerContributionMap = if (payerContributions.isNotEmpty()) {
            payerContributions.associate { payment ->
                displayName(payment.userId, payment.fullName) to payment.amount
            }
        } else {
            // Backward compatibility for older expenses
            mapOf(paidByDisplayName to amount)
        }

        val timestamp = runCatching {
            java.time.Instant.parse(createdAt).toEpochMilli()
        }.getOrElse {
            runCatching {
                java.time.LocalDateTime.parse(createdAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        }

        return GroupExpense(
            id = id.toString(),
            groupId = localGroupId,
            title = title,
            amount = amount,
            paidBy = paidByDisplayName,
            participants = shareMap.keys.toList(),
            shares = shareMap,
            splitMode = runCatching {
                SplitMode.valueOf(splitMode.uppercase())
            }.getOrDefault(SplitMode.EQUAL),
            createdAt = timestamp,
            payerContributions = payerContributionMap,
            createdByUserId = createdByUserId
        )
    }

    // Existing local operation retained for compatibility.
    @Synchronized
    fun add(expense: GroupExpense) {
        check(::appContext.isInitialized) {
            "GroupExpenseRepository.initialize(context) must be called first"
        }

        require(expense.amount > 0.0)
        require(expense.participants.isNotEmpty())

        _expenses.value = listOf(expense) + _expenses.value
        persist()
    }

    // Existing local operation retained for compatibility.
    @Synchronized
    fun delete(expenseId: String) {
        _expenses.value = _expenses.value.filterNot {
            it.id == expenseId
        }
        persist()
    }

    // Remove all cached expenses belonging to a deleted group.
    @Synchronized
    fun removeGroupExpenses(groupId: String) {
        _expenses.value = _expenses.value.filterNot {
            it.groupId == groupId
        }

        persist()
    }

    fun forGroup(groupId: String): List<GroupExpense> =
        _expenses.value
            .filter { it.groupId == groupId }
            .sortedByDescending { it.createdAt }

    fun totalForGroup(groupId: String): Double =
        forGroup(groupId).sumOf { it.amount }


    fun balancesForGroup(
        groupId: String,
        confirmedSettlements: List<GroupSettlementResponse> = emptyList()
    ): List<GroupMemberBalance> {

        val group = GroupRepository.groups.value
            .firstOrNull { it.id == groupId }
            ?: return emptyList()

        val groupExpenses = forGroup(groupId)

        fun toCents(amount: Double): Long {
            return java.math.BigDecimal.valueOf(amount)
                .movePointRight(2)
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact()
        }

        val members = (
                listOf("You") +
                        group.members +
                        groupExpenses.flatMap { expense ->
                            listOf(expense.paidBy) +
                                    expense.payerContributions.keys +
                                    expense.shares.keys
                        }
                ).distinct()

        val totalPaid = members.associateWith { 0L }.toMutableMap()
        val totalShare = members.associateWith { 0L }.toMutableMap()

        groupExpenses.forEach { expense ->

            val contributions = expense.payerContributions.ifEmpty {
                mapOf(expense.paidBy to expense.amount)
            }

            contributions.forEach { (payer, contribution) ->
                totalPaid[payer] =
                    (totalPaid[payer] ?: 0L) + toCents(contribution)
            }

            expense.shares.forEach { (person, share) ->
                totalShare[person] =
                    (totalShare[person] ?: 0L) + toCents(share)
            }
        }

        // Calculate the balance adjustments from confirmed settlements.
        val adjustments = mutableMapOf<String, Long>()
        val currentUserId = ProfileRepository.userId.value

        confirmedSettlements
            .filter { it.status == "CONFIRMED" }
            .forEach { settlement ->

                fun displayName(userId: Long, fullName: String): String {
                    if (userId == currentUserId) return "You"

                    return group.memberDetails
                        .firstOrNull { it.userId == userId }
                        ?.fullName
                        ?.takeIf { it.isNotBlank() }
                        ?: fullName
                }

                val debtor = displayName(
                    settlement.paidByUserId,
                    settlement.paidByName
                )

                val creditor = displayName(
                    settlement.receivedByUserId,
                    settlement.receivedByName
                )

                val amountCents = toCents(settlement.amount)

                adjustments[debtor] =
                    (adjustments[debtor] ?: 0L) + amountCents

                adjustments[creditor] =
                    (adjustments[creditor] ?: 0L) - amountCents
            }

        return members.map { member ->

            val paid = totalPaid[member] ?: 0L
            val share = totalShare[member] ?: 0L
            val adjustment = adjustments[member] ?: 0L

            GroupMemberBalance(
                member = member,
                totalPaid = paid / 100.0,
                totalShare = share / 100.0,
                netBalance = (paid - share + adjustment) / 100.0
            )
        }
    }


    fun settlementsForGroup(
        groupId: String,
        confirmedSettlements: List<GroupSettlementResponse> = emptyList()
    ): List<GroupSettlement> {

        val group = GroupRepository.groups.value
            .firstOrNull { it.id == groupId }
            ?: return emptyList()

        val groupExpenses = forGroup(groupId)
        val balances = mutableMapOf<String, Long>()

        val members = (
                listOf("You") +
                        group.members +
                        groupExpenses.flatMap { expense ->
                            listOf(expense.paidBy) +
                                    expense.payerContributions.keys +
                                    expense.shares.keys
                        }
                ).distinct()

        members.forEach {
            balances[it] = 0L
        }

        fun toCents(amount: Double): Long {
            return java.math.BigDecimal.valueOf(amount)
                .movePointRight(2)
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact()
        }

        // Calculate balances from group expenses.
        groupExpenses.forEach { expense ->

            val contributions = expense.payerContributions.ifEmpty {
                mapOf(expense.paidBy to expense.amount)
            }

            contributions.forEach { (payer, contribution) ->
                balances[payer] =
                    (balances[payer] ?: 0L) + toCents(contribution)
            }

            expense.shares.forEach { (person, share) ->
                balances[person] =
                    (balances[person] ?: 0L) - toCents(share)
            }
        }

        // Apply confirmed settlements from the backend.
        val currentUserId = ProfileRepository.userId.value

        confirmedSettlements
            .filter { it.status == "CONFIRMED" }
            .forEach { settlement ->

                fun displayName(userId: Long, fullName: String): String {
                    if (userId == currentUserId) return "You"

                    return group.memberDetails
                        .firstOrNull { it.userId == userId }
                        ?.fullName
                        ?.takeIf { it.isNotBlank() }
                        ?: fullName
                }

                val debtor = displayName(
                    settlement.paidByUserId,
                    settlement.paidByName
                )

                val creditor = displayName(
                    settlement.receivedByUserId,
                    settlement.receivedByName
                )

                val amountCents = toCents(settlement.amount)

                // The debtor's balance increases.
                balances[debtor] =
                    (balances[debtor] ?: 0L) + amountCents

                // The creditor's balance decreases.
                balances[creditor] =
                    (balances[creditor] ?: 0L) - amountCents
            }

        // Generate the remaining suggested settlements.
        val settlements = mutableListOf<GroupSettlement>()

        while (true) {

            val creditor = balances.entries
                .filter { it.value > 0L }
                .maxByOrNull { it.value }
                ?: break

            val debtor = balances.entries
                .filter { it.value < 0L }
                .minByOrNull { it.value }
                ?: break

            val transfer = minOf(
                creditor.value,
                -debtor.value
            )

            settlements.add(
                GroupSettlement(
                    from = debtor.key,
                    to = creditor.key,
                    amount = transfer / 100.0
                )
            )

            balances[creditor.key] = creditor.value - transfer
            balances[debtor.key] = debtor.value + transfer
        }

        return settlements
    }

    private fun persist() {
        if (!::appContext.isInitialized) return

        val key = currentExpensesKey() ?: return

        val array = JSONArray()

        _expenses.value.forEach { expense ->
            val sharesJson = JSONObject()

            expense.shares.forEach { (member, amount) ->
                sharesJson.put(member, amount)
            }

            val payerJson = JSONObject()

            expense.payerContributions.forEach { (member, amount) ->
                payerJson.put(member, amount)
            }

            array.put(JSONObject().apply {
                put("id", expense.id)
                put("groupId", expense.groupId)
                put("title", expense.title)
                put("amount", expense.amount)
                put("paidBy", expense.paidBy)
                put("participants", JSONArray(expense.participants))
                put("shares", sharesJson)
                put("splitMode", expense.splitMode.name)
                put("createdAt", expense.createdAt)
                put("payerContributions", payerJson)
                put("createdByUserId", expense.createdByUserId)
            })
        }

        appContext.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit {
            putString(key, array.toString())
        }
    }

    private fun decode(raw: String): List<GroupExpense> =
        runCatching {
            val array = JSONArray(raw)

            (0 until array.length()).map { index ->
                val obj = array.getJSONObject(index)

                val people =
                    obj.optJSONArray("participants") ?: JSONArray()

                val sharesJson =
                    obj.optJSONObject("shares") ?: JSONObject()

                val shares = mutableMapOf<String, Double>()

                sharesJson.keys().forEach { key ->
                    shares[key] = sharesJson.optDouble(key)
                }

                val payerJson = obj.optJSONObject("payerContributions") ?: JSONObject()
                val payerContributions = mutableMapOf<String, Double>()

                payerJson.keys().forEach { key ->
                    payerContributions[key] = payerJson.optDouble(key)
                }

                GroupExpense(
                    id = obj.optString(
                        "id",
                        UUID.randomUUID().toString()
                    ),
                    groupId = obj.optString("groupId"),
                    title = obj.optString("title"),
                    amount = obj.optDouble("amount"),
                    paidBy = obj.optString("paidBy"),
                    participants = (0 until people.length()).map {
                        people.optString(it)
                    },
                    shares = shares,
                    splitMode = runCatching {
                        SplitMode.valueOf(
                            obj.optString("splitMode", "EQUAL")
                        )
                    }.getOrDefault(SplitMode.EQUAL),
                    createdAt = obj.optLong(
                        "createdAt",
                        System.currentTimeMillis()
                    ),
                    payerContributions = payerContributions,
                    createdByUserId = obj
                        .takeIf { it.has("createdByUserId") && !it.isNull("createdByUserId") }
                        ?.optLong("createdByUserId")
                )

            }

        }.getOrDefault(emptyList())
}

/** Returns exact cent-rounded shares. The final participant receives any rounding remainder. */
fun calculateShares(
    amount: Double,
    participants: List<String>,
    mode: SplitMode,
    customAmounts: Map<String, Double> = emptyMap(),
    percentages: Map<String, Double> = emptyMap()
): Map<String, Double> {
    require(amount.isFinite() && amount > 0.0 && participants.isNotEmpty())

    val amountCents = java.math.BigDecimal.valueOf(amount)
        .movePointRight(2)
        .setScale(0, java.math.RoundingMode.HALF_UP)
        .longValueExact()

    require(amountCents > 0L)

    val sourceValues = when (mode) {
        SplitMode.EQUAL -> participants.associateWith { 1.0 }
        SplitMode.CUSTOM -> customAmounts
        SplitMode.PERCENTAGE -> percentages
    }

    val weights = participants.associateWith { person ->
        val value = sourceValues[person]

        require(
            value != null &&
                    value.isFinite() &&
                    value >= 0.0
        ) {
            "Every selected participant needs a valid split value"
        }

        java.math.BigDecimal.valueOf(value)
    }

    val totalWeight = weights.values.fold(
        java.math.BigDecimal.ZERO
    ) { total, value ->
        total.add(value)
    }

    require(totalWeight > java.math.BigDecimal.ZERO)

    when (mode) {
        SplitMode.EQUAL -> Unit

        SplitMode.CUSTOM -> {
            val customCents = totalWeight
                .movePointRight(2)
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .longValueExact()

            require(kotlin.math.abs(customCents - amountCents) <= 0L)
        }

        SplitMode.PERCENTAGE -> require(
            totalWeight.subtract(
                java.math.BigDecimal("100.00")
            ).abs() <= java.math.BigDecimal("0.01")
        )
    }

    var assignedCents = 0L

    return participants.mapIndexed { index, person ->
        val shareCents =
            if (index == participants.lastIndex) {
                amountCents - assignedCents
            } else {
                java.math.BigDecimal.valueOf(amountCents)
                    .multiply(weights.getValue(person))
                    .divide(
                        totalWeight,
                        0,
                        java.math.RoundingMode.DOWN
                    )
                    .longValueExact()
            }

        assignedCents += shareCents

        person to shareCents / 100.0
    }.toMap()
}
