package com.example.expensetrackerandroidapp.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.DashboardTransaction
import com.example.expensetrackerandroidapp.data.RemoteTransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import kotlinx.coroutines.launch

private val IncomeGreen = Color(0xFF16865B)
private val ExpenseRed = Color(0xFFD05E3F)
private val ReportBlue = Color(0xFF5267D8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }

    val reportCardColor =
        if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
            Color.White
        } else {
            MaterialTheme.colorScheme.surface
        }

    // Local transactions are retained as a fallback.
    val localTransactions by TransactionRepository.transactions.collectAsState()

    // Server transactions become the primary data source.
    var serverTransactions by remember {
        mutableStateOf<List<DashboardTransaction>?>(null)
    }

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val transactions = serverTransactions ?: localTransactions


    LaunchedEffect(Unit) {
        isLoading = true

        val result = RemoteTransactionRepository.getTransactions(context)

        result.onSuccess { serverData ->
            serverTransactions = serverData
            loadError = null
        }.onFailure { error ->
        loadError = ApiErrorHandler.getErrorMessage(error)
    }

        isLoading = false
    }

    val refreshReports: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    RemoteTransactionRepository.getTransactions(context)
                        .onSuccess { serverData ->
                            serverTransactions = serverData
                            loadError = null
                        }
                        .onFailure { error ->
                            loadError = ApiErrorHandler.getErrorMessage(error)
                        }
                } finally {
                    isRefreshing = false
                }
            }
        }
    }
    var period by remember { mutableStateOf("All time") }

    val filtered = remember(transactions, period) {
        if (period == "All time") transactions else transactions.filter { isCurrentMonth(it.date) }
    }
    val income = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val expenses = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val balance = income - expenses
    val categories = filtered.filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.category.ifBlank { "Other" } }
        .mapValues { it.value.sumOf { tx -> tx.amount } }
        .toList()
        .sortedByDescending { it.second }

    fun money(value: Double) = "₹" + String.format(Locale.forLanguageTag("en-IN"), "%,.2f", value)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports & Analytics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = refreshReports,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            item {
                when {
                    isLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Loading reports...")
                        }
                    }

                    loadError != null -> {
                        Text(
                            text = " $loadError",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    serverTransactions != null -> {
                        Text(
                            text = "Reports synced with server",
                            color = IncomeGreen,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("This month", "All time").forEach {
                        FilterChip(
                            selected = period == it,
                            onClick = { period = it },
                            label = { Text(it) }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryCard("Income", money(income), IncomeGreen, Modifier.weight(1f), reportCardColor)
                    SummaryCard("Expenses", money(expenses), ExpenseRed, Modifier.weight(1f), reportCardColor)
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = reportCardColor
                    )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Net balance", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            money(balance),
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (balance >= 0) IncomeGreen else ExpenseRed
                        )
                        Text(
                            if (balance >= 0) "You are spending within your income" else "Your expenses are higher than your income",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = reportCardColor
                    )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Income vs expenses",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val maxValue = maxOf(income, expenses, 1.0)
                        ComparisonBar("Income", income, maxValue, IncomeGreen, money(income))
                        ComparisonBar("Expenses", expenses, maxValue, ExpenseRed, money(expenses))
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = reportCardColor
                    )
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Expense by category",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (categories.isEmpty()) {
                            Text(
                                "No expense data for this period.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        categories.forEachIndexed { index, pair ->
                            val fraction = (pair.second / expenses.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pair.first, fontWeight = FontWeight.Medium)
                                    Text(money(pair.second), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                    color = listOf(
                                        ReportBlue,
                                        IncomeGreen,
                                        Color(0xFFE39A35),
                                        Color(0xFF9B59B6),
                                        Color(0xFF2999A5)
                                    )[index % 5],
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Transaction summary (${filtered.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Text("No transactions found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            items(filtered) { tx ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(reportCardColor, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tx.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${tx.category} • ${tx.date}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        (if (tx.type == TransactionType.INCOME) "+ " else "− ") + money(tx.amount),
                        color = if (tx.type == TransactionType.INCOME) IncomeGreen else ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    amount: String,
    tint: Color,
    modifier: Modifier = Modifier,
    cardColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(amount, color = tint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun ComparisonBar(label: String, amount: Double, maxAmount: Double, tint: Color, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontWeight = FontWeight.Medium)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { (amount / maxAmount).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            color = tint,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

private fun isCurrentMonth(raw: String): Boolean {
    if (raw.equals("Today", true) || raw.equals("Yesterday", true)) {
        return true
    }

    val now = Calendar.getInstance()

    val fullDate = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
    }.getOrNull()

    val parsedDate = fullDate ?: runCatching {
        SimpleDateFormat("MMM d", Locale.ENGLISH).parse(raw)
    }.getOrNull()

    if (parsedDate == null) return false

    val date = Calendar.getInstance().apply {
        time = parsedDate
        if (fullDate == null) {
            set(Calendar.YEAR, now.get(Calendar.YEAR))
        }
    }

    return date.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
            date.get(Calendar.YEAR) == now.get(Calendar.YEAR)
}
