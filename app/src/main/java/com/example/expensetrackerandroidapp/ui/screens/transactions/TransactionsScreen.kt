package com.example.expensetrackerandroidapp.ui.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.DashboardTransaction
import com.example.expensetrackerandroidapp.data.RemoteTransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionType
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

private enum class HistoryFilter(val label: String) { ALL("All"), EXPENSE("Expenses"), INCOME("Income") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(onBack: () -> Unit, onAddExpense: () -> Unit, onAddIncome: () -> Unit) {
    val context = LocalContext.current

    val localTransactions by TransactionRepository.transactions.collectAsState()

    var serverTransactions by remember {
        mutableStateOf<List<DashboardTransaction>?>(null)
    }

    var serverError by remember {
        mutableStateOf<String?>(null)
    }

    var isLoading by remember {
        mutableStateOf(value = true)
    }
    var isRefreshing by remember {
        mutableStateOf(false)
    }

    var actionError by remember {
        mutableStateOf<String?>(null)
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        isLoading = true

        val result = RemoteTransactionRepository.getTransactions(context)

        result.onSuccess {
            serverTransactions = it
            serverError = null
        }.onFailure { error ->
            serverError = ApiErrorHandler.getErrorMessage(error)
        }

        isLoading = false
    }
    val refreshTransactions: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    RemoteTransactionRepository.getTransactions(context)
                        .onSuccess { result ->
                            serverTransactions = result
                            serverError = null
                        }
                        .onFailure { error ->
                            serverError = ApiErrorHandler.getErrorMessage(error)
                        }
                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    val allTransactions = serverTransactions ?: localTransactions
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var selected by remember { mutableStateOf<DashboardTransaction?>(null) }
    var confirmDelete by remember { mutableStateOf(value = false) }
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }
    val filtered = remember(allTransactions, search, filter) {
        allTransactions.filter { item ->
            val matchesType = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.EXPENSE -> item.type == TransactionType.EXPENSE
                HistoryFilter.INCOME -> item.type == TransactionType.INCOME
            }
            val q = search.trim()
            matchesType && (q.isBlank() || item.title.contains(q, true) || item.category.contains(q, true) || item.note.contains(q, true))
        }
    }
    val totalExpense = allTransactions.asSequence().filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val totalIncome = allTransactions.asSequence().filter { it.type == TransactionType.INCOME }.sumOf { it.amount }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Transactions",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(
                            "Back",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary,
                )
            )
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(235.dp)) {
                FloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = Color(0xFFE45C48),
                    contentColor = Color.White,
                ) { Text("− ₹", fontWeight = FontWeight.Bold) }
                FloatingActionButton(
                    onClick = onAddIncome,
                    containerColor = Color(0xFF16A36A),
                    contentColor = Color.White,
                ) { Text("+ ₹", fontWeight = FontWeight.Bold) }
            }
        }
    ) { paddingValues: PaddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = refreshTransactions,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                Modifier.fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryTile(
                        "Income",
                        currency.format(totalIncome),
                        Color(0xFF16A36A),
                        Modifier.weight(1f)
                    )
                    SummaryTile(
                        "Expenses",
                        currency.format(totalExpense),
                        Color(0xFFE45C48),
                        Modifier.weight(1f)
                    )
                }

                if (isLoading) {
                    Text("Loading transactions...")
                }

                val sErr = serverError
                if (sErr != null) {
                    Text(
                        " $sErr",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                    )
                }

                val aErr = actionError
                if (aErr != null) {
                    Text(
                        aErr,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = { Text("Search title, category or note") },
                    leadingIcon = { Text("⌕", fontSize = 22.sp) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            TextButton(onClick = { search = "" }) { Text("Clear") }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (item in HistoryFilter.entries) {
                        FilterChip(
                            selected = filter == item,
                            onClick = { filter = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${filtered.size} transactions",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Tap an item for details",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "No transactions found",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Try another search or filter.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            HistoryRow(
                                item,
                                currency.format(item.amount)
                            ) { selected = item }
                        }
                    }
                }
            }
        }
    }

    val selectedTransaction = selected
    if (selectedTransaction != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(selectedTransaction.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text((if (selectedTransaction.type == TransactionType.INCOME) "+ " else "− ") + currency.format(selectedTransaction.amount), color = if (selectedTransaction.type == TransactionType.INCOME) Color(0xFF16A36A) else Color(0xFFE45C48), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    DetailLine("Type", if (selectedTransaction.type == TransactionType.INCOME) "Income" else "Expense")
                    DetailLine("Category", selectedTransaction.category)
                    DetailLine("Date", selectedTransaction.date)
                    DetailLine("Payment", selectedTransaction.paymentMethod)
                    if (selectedTransaction.note.isNotBlank()) DetailLine("Note", selectedTransaction.note)
                }
            },
            confirmButton = { TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Close") } }
        )
    }

    if (confirmDelete && (selected != null)) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete transaction?") },
            text = { Text("This transaction will be removed from this device and dashboard totals will be recalculated.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val transaction = selected

                        if (transaction != null) {
                            val transactionId = transaction.id.toLongOrNull()

                            if (transactionId == null) {
                                actionError = "Invalid transaction ID"
                            } else {
                                scope.launch {
                                    val result =
                                        RemoteTransactionRepository.deleteTransaction(
                                            context,
                                            transactionId
                                        )

                                    result.onSuccess {
                                        confirmDelete = false
                                        selected = null
                                        actionError = null

                                        val refreshed =
                                            RemoteTransactionRepository.getTransactions(context)

                                        refreshed.onSuccess {
                                            serverTransactions = it
                                            serverError = null
                                        }.onFailure { error ->
                                            serverError = ApiErrorHandler.getErrorMessage(error)
                                        }
                                    }.onFailure { error ->
                                        actionError = ApiErrorHandler.getErrorMessage(error)
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SummaryTile(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(15.dp)) {
        Column(Modifier.padding(13.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HistoryRow(item: DashboardTransaction, amount: String, onClick: () -> Unit) {
    val income = item.type == TransactionType.INCOME
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
            Text(if (income) "↗" else "↘", color = if (income) Color(0xFF16A36A) else Color(0xFFE45C48), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
            Text("${item.category} • ${item.date}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
        }
        Text((if (income) "+ " else "− ") + amount, color = if (income) Color(0xFF16A36A) else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
