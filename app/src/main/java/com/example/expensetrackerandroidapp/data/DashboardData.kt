package com.example.expensetrackerandroidapp.data

enum class TransactionType { INCOME, EXPENSE }
data class DashboardTransaction(
    val title: String,
    val category: String,
    val date: String,
    val amount: Double,
    val type: TransactionType,
    val paymentMethod: String = "Cash",
    val note: String = "",
    val id: String = java.util.UUID.randomUUID().toString()
)
object DashboardData {
    val transactions = listOf(
        DashboardTransaction("Grocery Shopping", "Food & Grocery", "Today", 1250.0, TransactionType.EXPENSE),
        DashboardTransaction("Monthly Salary", "Salary", "Today", 35000.0, TransactionType.INCOME),
        DashboardTransaction("Electricity Bill", "Bills", "Yesterday", 1850.0, TransactionType.EXPENSE),
        DashboardTransaction("Freelance Work", "Other Income", "Nov 18", 5000.0, TransactionType.INCOME),
        DashboardTransaction("Fuel", "Transport", "Nov 17", 1200.0, TransactionType.EXPENSE)
    )
}
