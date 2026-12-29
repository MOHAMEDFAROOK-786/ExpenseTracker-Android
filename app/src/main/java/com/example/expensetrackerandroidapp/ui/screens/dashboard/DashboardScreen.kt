package com.example.expensetrackerandroidapp.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.DashboardTransaction
import com.example.expensetrackerandroidapp.data.GroupExpense
import com.example.expensetrackerandroidapp.data.GroupExpenseRepository
import com.example.expensetrackerandroidapp.data.GroupRepository
import com.example.expensetrackerandroidapp.data.ProfileRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import kotlinx.coroutines.launch
import com.example.expensetrackerandroidapp.data.TransactionType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.expensetrackerandroidapp.data.NotificationRepository
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.expensetrackerandroidapp.data.RemoteTransactionRepository.getTransactions

@Composable
fun DashboardScreen(
    onTransactions: () -> Unit,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onGroups: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onReports: () -> Unit,
    onProfile: () -> Unit,
    onNotifications: () -> Unit = {},
    onOpenGroup: (String) -> Unit,
) {
    var groupMode by remember { mutableStateOf(false) }
    var spendingChartType by remember {
        mutableStateOf(TransactionType.EXPENSE)
    }




    val currentDate = remember { LocalDate.now() }
    val currentYear = remember { currentDate.year }
    val currentMonth = remember { currentDate.monthValue }
    val unreadCount by NotificationRepository.unreadCount.collectAsState()
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var selectedWeek by remember {
        mutableIntStateOf(
            (
                    (
                            currentDate.dayOfMonth +
                                    currentDate.withDayOfMonth(1).dayOfWeek.value - 2
                            ) / 7
                    ) + 1
        )
    }

    val firstWeekMonday = remember(selectedYear, selectedMonth) {
        val firstDayOfMonth = LocalDate.of(selectedYear, selectedMonth, 1)
        val dayOfWeek = firstDayOfMonth.dayOfWeek.value
        val daysBackToMonday = dayOfWeek - 1
        firstDayOfMonth.minusDays(daysBackToMonday.toLong())
    }

    val lastDayOfMonth = remember(selectedYear, selectedMonth) {
        LocalDate.of(selectedYear, selectedMonth, 1).plusMonths(1).minusDays(1)
    }

    val weeksInMonth = remember(firstWeekMonday, lastDayOfMonth) {
        val daysDiff = java.time.temporal.ChronoUnit.DAYS.between(firstWeekMonday, lastDayOfMonth)
        ((daysDiff / 7) + 1).toInt()
    }

    val selectedWeekStart = remember(firstWeekMonday, selectedWeek, weeksInMonth) {
        firstWeekMonday.plusDays(((selectedWeek.coerceIn(1, weeksInMonth) - 1) * 7).toLong())
    }

    val context = LocalContext.current
    val currentLocale = LocalConfiguration.current.locales[0]

    // Existing local transactions
    val localTransactions by TransactionRepository.transactions.collectAsState()

    // Transactions received from Spring Boot
    var serverTransactions by remember {
        mutableStateOf<List<DashboardTransaction>?>(null)
    }

    var serverError by remember {
        mutableStateOf<String?>(null)
    }

    var isLoadingServerTransactions by remember {
        mutableStateOf(true)
    }
    var isRefreshing by remember { mutableStateOf(false) }

    val profile by ProfileRepository.profile.collectAsState()
    val scope = rememberCoroutineScope()

// Load authenticated user's personal transactions
    LaunchedEffect(context) {
        isLoadingServerTransactions = true
        serverError = null

        try {
            getTransactions(context)
                .onSuccess { result ->
                    serverTransactions = result
                }
                .onFailure { error ->
                    serverError = error.message ?: "Unable to load transactions"
                }
        } finally {
            isLoadingServerTransactions = false
        }
    }

    val refreshDashboard: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    getTransactions(context)
                        .onSuccess { result ->
                            serverTransactions = result
                            serverError = null
                        }
                        .onFailure { error ->
                            serverError = error.message
                                ?: "Unable to refresh transactions"
                        }
                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    // Use server data when available; otherwise retain local data
    val transactions = serverTransactions ?: localTransactions

    // Calculate dashboard totals from the selected data source
    val income = transactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }

    val expenses = transactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
    }






    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = refreshDashboard,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    // Greeting and username
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        val userName = profile.name
                            .trim()
//                            .substringBefore(" ")
                            .ifBlank { "User" }

                        Text(
                            text = "Hello, $userName 👋",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = "Welcome back!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                )
                                .clickable(onClick = onNotifications),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "\uD83D\uDD14",
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(17.dp)
                                        .background(Color(0xFFE53935), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Box(
                            Modifier
                                .size(42.dp)
                                .background(
                                    Color(0xFF054BFD),
                                    CircleShape
                                )
                                .clickable(onClick = onProfile),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                profile.name.firstOrNull()?.uppercase() ?: "U",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(4.dp)) {
                    ModeTab("Personal", !groupMode, Modifier.weight(1f)) { groupMode = false }
                    ModeTab("Group", groupMode, Modifier.weight(1f)) { groupMode = true }
                }
            }
            if (!groupMode) {
                item {
                    when {
                        isLoadingServerTransactions -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Loading your transactions...",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        serverError != null -> {
                            Text(
                                "No internet , check your internet connection...",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }

                        serverTransactions != null -> {
                            Text(
                                "Transactions synced with server",
                                color = Color(0xFF16A36A),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            if (groupMode) {
                item {
                    GroupModeDashboard(
                        onOpenGroup = onOpenGroup,
                        onViewAllGroups = onGroups,
                    )
                }
            } else {
                item {
                    BalanceOverviewCard(
                        balance = currency.format(income - expenses),
                        income = currency.format(income),
                        expenses = currency.format(expenses)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SummaryCard("Income", currency.format(income), Color(0xFF16A36A), Modifier.weight(1f))
                        SummaryCard("Expenses", currency.format(expenses), Color(0xFFEF654F), Modifier.weight(1f))
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Spending overview",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                modifier = Modifier
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(3.dp)
                            ) {
                                listOf(
                                    TransactionType.EXPENSE to "Expense",
                                    TransactionType.INCOME to "Income"
                                ).forEach { (type, label) ->
                                    Surface(
                                        modifier = Modifier.clickable {
                                            spendingChartType = type
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (spendingChartType == type)
                                            Color(0xFF054BFD)
                                        else
                                            Color.Transparent
                                    ) {
                                        Text(
                                            label,
                                            modifier = Modifier.padding(
                                                horizontal = 9.dp,
                                                vertical = 6.dp
                                            ),
                                            color = if (spendingChartType == type)
                                                Color.White
                                            else
                                                MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Month selector
                            var monthMenuExpanded by remember { mutableStateOf(false) }
                            val monthDisplayName = remember(selectedMonth, currentLocale) {
                                val cal = Calendar.getInstance().apply { set(Calendar.MONTH, selectedMonth - 1) }
                                SimpleDateFormat("MMM", currentLocale).format(cal.time)
                            }

                            Box {
                                OutlinedButton(
                                    onClick = { monthMenuExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        monthDisplayName,
                                        fontSize = 11.sp
                                    )
                                }

                                DropdownMenu(
                                    expanded = monthMenuExpanded,
                                    onDismissRequest = { monthMenuExpanded = false }
                                ) {
                                    (1..12).forEach { month ->
                                        val monthFull = remember(month, currentLocale) {
                                            val cal = Calendar.getInstance().apply { set(Calendar.MONTH, month - 1) }
                                            SimpleDateFormat("MMMM", currentLocale).format(cal.time)
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(monthFull)
                                            },
                                            onClick = {
                                                selectedMonth = month
                                                selectedWeek = 1
                                                monthMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Year selector
                            var yearMenuExpanded by remember { mutableStateOf(false) }

                            Box {
                                OutlinedButton(
                                    onClick = { yearMenuExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("$selectedYear", fontSize = 11.sp)
                                }

                                DropdownMenu(
                                    expanded = yearMenuExpanded,
                                    onDismissRequest = { yearMenuExpanded = false }
                                ) {
                                    (currentYear - 5..currentYear + 1).forEach { year ->
                                        DropdownMenuItem(
                                            text = { Text("$year") },
                                            onClick = {
                                                selectedYear = year
                                                selectedWeek = 1
                                                yearMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Week selector
                            var weekMenuExpanded by remember { mutableStateOf(false) }

                            Box {
                                OutlinedButton(
                                    onClick = { weekMenuExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Week $selectedWeek", fontSize = 11.sp)
                                }

                                DropdownMenu(
                                    expanded = weekMenuExpanded,
                                    onDismissRequest = { weekMenuExpanded = false }
                                ) {
                                    (1..weeksInMonth).forEach { week ->
                                        DropdownMenuItem(
                                            text = { Text("Week $week") },
                                            onClick = {
                                                selectedWeek = week
                                                weekMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    if (spendingChartType == TransactionType.EXPENSE)
                                        "Weekly expenses"
                                    else
                                        "Weekly income",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.height(12.dp))
                                SpendingChart(
                                    modifier = Modifier.fillMaxWidth().height(112.dp),
                                    transactions = transactions,
                                    spendingChartType = spendingChartType,
                                    weekStart = selectedWeekStart
                                )
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    repeat(7) { index ->
                                        val day = selectedWeekStart.plusDays(index.toLong())

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                day.format(
                                                    DateTimeFormatter.ofPattern("EEE", currentLocale)
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 10.sp
                                            )

                                            Text(
                                                day.format(
                                                    DateTimeFormatter.ofPattern("d")
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Quick actions", color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ActionButton("＋", "Add expense", Color(0xFFFFF0ED), Color(0xFFE45C48), Modifier.weight(1f), onAddExpense)
                            ActionButton("＋", "Add income", Color(0xFFE9F8F0), Color(0xFF16A36A), Modifier.weight(1f), onAddIncome)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Recent transactions", color = MaterialTheme.colorScheme.onBackground, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("See all", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onTransactions))
                    }
                }
                items(
                    items = transactions.take(4),
                    key = { it.id }
                ) { transaction ->
                    TransactionRow(transaction, currency.format(transaction.amount))
                }
            }
        }
    }
}
}


@Composable
private fun GroupModeDashboard(
    onOpenGroup: (String) -> Unit,
    onViewAllGroups: () -> Unit,
) {
    val currentUserId by ProfileRepository.userId.collectAsState()

    val groups by GroupRepository.groups.collectAsState()
    val allExpenses by GroupExpenseRepository.expenses.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(currentUserId, lifecycleOwner) {
        if (currentUserId != null) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(
                Lifecycle.State.RESUMED
            ) {
                GroupRepository.refresh().onSuccess {
                    GroupRepository.groups.value.forEach { group ->
                        GroupExpenseRepository.refreshFromServer(group.id)
                    }
                }
            }
        }
    }

    val groupExpenses = allExpenses
    val totalExpenses = groupExpenses.sumOf { it.amount }
    val yourShare = groupExpenses.sumOf { it.shares["You"] ?: 0.0 }
    val currency = remember { NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GroupBalanceOverviewCard(
            totalExpenses = currency.format(totalExpenses),
            yourShare = currency.format(yourShare)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("My groups", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("View all", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onViewAllGroups))
        }
        if (groups.isEmpty()) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No groups yet", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Text("Create a group and invite people to track shared spending.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onViewAllGroups) { Text("Create or join a group") }
                }
            }
        } else {
            groups.forEach { group ->
                val expenses = groupExpenses.filter { it.groupId == group.id }
                val groupTotal = expenses.sumOf { it.amount }
                val myGroupShare = expenses.sumOf { it.shares["You"] ?: 0.0 }
                Card(
                    Modifier.fillMaxWidth().clickable { onOpenGroup(group.id) },
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(11.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text("👥", fontSize = 16.sp, modifier = Modifier.padding(10.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(group.name, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("${group.members.size + 1} members", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            }
                            Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 24.sp)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .45f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Group expenses", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                Text(currency.format(groupTotal), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Your share", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                Text(currency.format(myGroupShare), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                        if (group.members.isNotEmpty()) {
                            Text(
                                "PEOPLE",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                (listOf("You") + group.members).take(5).forEach { member ->
                                    val name = GroupRepository.getMemberDisplayName(group.id, member)

                                    Text(
                                        name,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (group.members.size > 4) {
                                    Text(
                                        "+${group.members.size - 4} more members",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text("Recent group activity", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        val recent = groupExpenses.asSequence().sortedByDescending { it.createdAt }.take(6).toList()
        if (recent.isEmpty()) {
            Text("No shared transactions yet. Add the first expense inside a group.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } else {
            recent.forEach { expense ->
                val groupName = groups.firstOrNull { it.id == expense.groupId }?.name ?: "Group"
                GroupActivityRow(
                    expense,
                    groupId = expense.groupId,
                    groupName = groupName,
                    amount = currency.format(expense.amount)
                )
            }
        }
        Text(
            "Member online status and live updates will be available after accounts and the backend are connected.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun GroupActivityRow(
    expense: GroupExpense,
    groupId: String,
    groupName: String,
    amount: String
) {
    val payers = expense.payerContributions.ifEmpty {
        mapOf(expense.paidBy to expense.amount)
    }

    val currentLocale = LocalConfiguration.current.locales[0]

    Row(
        Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(14.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (expense.paidBy == "You") "Y"
                else expense.paidBy.take(1).uppercase(),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(Modifier.weight(1f)) {
            Text(
                expense.title,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )

            Text(
                groupName,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )

            Text(
                "Paid by",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )

            payers.forEach { (payer, contribution) ->
                val name = GroupRepository.getMemberDisplayName(
                    groupId,
                    payer
                )

                Text(
                    "$name · ₹${"%.2f".format(contribution)}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                SimpleDateFormat(
                    "dd MMM, hh:mm a",
                    currentLocale
                ).format(Date(expense.createdAt)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }

        Text(
            amount,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) Color(0xFF054BFD) else Color.Transparent,
        contentColor = if (selected) Color.White
        else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
private fun BalanceOverviewCard(
    balance: String,
    income: String,
    expenses: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF02153A), // Deep Blue
                            Color(0xFF054BFD),
                            Color(0xFF02153A)
                        )
                    )
                )
                .padding(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "TOTAL BALANCE",
                        color = Color.White.copy(alpha = .82f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        balance,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = .16f)
                ) {
                    Text("₹", Modifier.padding(horizontal = 15.dp, vertical = 10.dp),
                        color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = Color.White.copy(alpha = .22f))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("↗  Income", color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(income, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("↘  Expenses", color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(expenses, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GroupBalanceOverviewCard(
    totalExpenses: String,
    yourShare: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(  Color(0xFF02153A), // Deep Blue
                            Color(0xFF054BFD),
                            Color(0xFF02153A))
                    )
                )
                .padding(22.dp)
        ) {
            Text("SHARED GROUP OVERVIEW", color = Color.White.copy(alpha = .82f),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            Text(totalExpenses, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("Total expenses across your groups", color = Color.White.copy(alpha = .82f), fontSize = 12.sp)
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Color.White.copy(alpha = .22f))
            Spacer(Modifier.height(14.dp))
            Text("YOUR TOTAL SHARE", color = Color.White.copy(alpha = .82f),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = .8.sp)
            Spacer(Modifier.height(4.dp))
            Text(yourShare, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Your share from recorded group expenses", color = Color.White.copy(alpha = .82f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                fontWeight = FontWeight.Medium)
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
private fun ActionButton(
    symbol: String,
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 62.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(shape = CircleShape, color = bg) {
                Text(symbol, Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    color = fg, fontSize = 23.sp, fontWeight = FontWeight.Normal)
            }
            Spacer(Modifier.width(9.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TransactionRow(item: DashboardTransaction, amount: String) {
    val isIncome = item.type == TransactionType.INCOME
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isIncome) Color(0xFF16A36A).copy(alpha = .13f)
                else MaterialTheme.colorScheme.errorContainer
            ) {
                Text(if (isIncome) "↗" else "↘", Modifier.padding(11.dp),
                    color = if (isIncome) Color(0xFF16A36A) else MaterialTheme.colorScheme.error,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(3.dp))
                Text("${item.category} • ${item.date}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Text((if (isIncome) "+ " else "− ") + amount,
                color = if (isIncome) Color(0xFF16A36A) else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SpendingChart(
    modifier: Modifier = Modifier,
    transactions: List<DashboardTransaction>,
    spendingChartType: TransactionType,
    weekStart: LocalDate
) {
    val dailyAmounts = MutableList(7) { 0.0 }

    val today = LocalDate.now()
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    dateFormat.isLenient = false

    transactions
        .filter { it.type == spendingChartType }
        .forEach { tx ->

            val txDate: LocalDate? = when {
                tx.date.equals("Today", ignoreCase = true) ->
                    today

                tx.date.equals("Yesterday", ignoreCase = true) ->
                    today.minusDays(1)

                else -> {
                    runCatching {
                        LocalDate.parse(tx.date, DateTimeFormatter.ISO_LOCAL_DATE)
                    }.getOrNull()
                        ?: runCatching {
                            val parsed = SimpleDateFormat(
                                "MMM d",
                                Locale.ENGLISH
                            ).parse(tx.date)

                            parsed?.let {
                                val cal = Calendar.getInstance().apply { time = it }
                                LocalDate.of(
                                    weekStart.year,
                                    cal.get(Calendar.MONTH) + 1,
                                    cal.get(Calendar.DAY_OF_MONTH)
                                )
                            }
                        }.getOrNull()
                }
            }

            if (txDate != null) {
                val diffDays = java.time.temporal.ChronoUnit.DAYS.between(weekStart, txDate)
                if (diffDays in 0..6) {
                    dailyAmounts[diffDays.toInt()] += tx.amount
                }
            }
        }

    val maxAmount = dailyAmounts.maxOrNull() ?: 0.0

    val weekEnd = weekStart.plusDays(6)

    val todayIndex = if (!today.isBefore(weekStart) && !today.isAfter(weekEnd)) {
        java.time.temporal.ChronoUnit.DAYS.between(weekStart, today).toInt().takeIf { it in 0..6 }
    } else {
        null
    }

    val selectedBarColor = MaterialTheme.colorScheme.primary
    val normalBarColor =
        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)

    val amountFormatter = remember {
        NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("en-IN")
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        dailyAmounts.forEachIndexed { index, amount ->

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "₹${amountFormatter.format(amount)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 8.sp,
                    maxLines = 1,
                    softWrap = false
                )

                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val heightRatio = if (maxAmount > 0.0) {
                        (amount / maxAmount).toFloat()
                    } else {
                        0f
                    }

                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .fillMaxHeight(heightRatio)
                            .background(
                                color = if (index == todayIndex)
                                    selectedBarColor
                                else
                                    normalBarColor,
                                shape = RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 6.dp
                                )
                            )
                    )
                }
            }
        }
    }
}
