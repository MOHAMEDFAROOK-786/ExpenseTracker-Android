package com.example.expensetrackerandroidapp.ui.screens.groups

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.expensetrackerandroidapp.data.*
import com.example.expensetrackerandroidapp.data.remote.GroupExpenseCreateRequest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler
import com.example.expensetrackerandroidapp.data.remote.GroupSettlementResponse
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupExpensesScreen(
    groupId: String,
    onBack: () -> Unit,
    openSettlementDetails: Boolean = false,
) {
    val groups by GroupRepository.groups.collectAsState()
    val allExpenses by GroupExpenseRepository.expenses.collectAsState()
    val group = groups.firstOrNull { (id) -> id == groupId }
    val expenses = allExpenses.asSequence().filter { exp -> exp.groupId == groupId }.sortedByDescending { exp -> exp.createdAt }.toList()
    var showAdd by remember { mutableStateOf(value = false) }
    var selectedActivityFilter by remember { mutableStateOf("All") }
    var showSettlementDetails by remember { mutableStateOf(value = openSettlementDetails) }
    var showMemberBalanceDetails by remember { mutableStateOf(value = false) }
    val currentUserId by ProfileRepository.userId.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(value = false) }
    var isRefreshing by remember { mutableStateOf(value = false) }
    var actionError by remember { mutableStateOf("") }
    var actionMessage by remember { mutableStateOf("") }
    var recordedSettlements by remember {
        mutableStateOf<List<GroupSettlementResponse>>(emptyList())
    }
    var successMessage by remember { mutableStateOf("") }
    LaunchedEffect(groupId) {
        isLoading = true
        actionError = ""

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            GroupRepository.refresh()
                .onFailure { error ->
                    actionError = ApiErrorHandler.getErrorMessage(error)
                }
        }

        GroupExpenseRepository.refreshFromServer(groupId)
            .onFailure { error ->
                actionError = ApiErrorHandler.getErrorMessage(error)
            }

        GroupSettlementRepository.getSettlements(groupId)
            .onSuccess { result ->
                recordedSettlements = result
            }
            .onFailure { error ->
                actionError = ApiErrorHandler.getErrorMessage(error)
            }

        isLoading = false
    }

    LaunchedEffect(successMessage) {
        if (successMessage.isNotBlank()) {
            delay(2000.milliseconds)
            successMessage = ""
        }
    }
    val refreshGroupExpenses: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    GroupExpenseRepository.refreshFromServer(groupId)
                        .onFailure { error ->
                            actionError = ApiErrorHandler.getErrorMessage(error)
                        }

                    GroupSettlementRepository.getSettlements(groupId)
                        .onSuccess { result ->
                            recordedSettlements = result
                            actionError = ""
                        }
                        .onFailure { error ->
                            actionError = ApiErrorHandler.getErrorMessage(error)
                        }
                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            group?.name ?: "Group expenses",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Shared group activity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            if (group != null) FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Text("+", style = MaterialTheme.typography.headlineSmall) }
        }
    ) { padding: PaddingValues ->
        if (group == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Group not found")
            }
        } else {
            val groupTotal = expenses.sumOf { it.amount }
            val yourTotalShare = expenses.sumOf { it.shares["You"] ?: 0.0 }
            val settlements = GroupExpenseRepository.settlementsForGroup(
                groupId = groupId,
                confirmedSettlements = recordedSettlements
            )
            val memberBalances = GroupExpenseRepository
                .balancesForGroup(
                    groupId = groupId,
                    confirmedSettlements = recordedSettlements
                )
                .filter { balance ->
                    (abs(balance.totalPaid) > 0.005) ||
                            (abs(balance.totalShare) > 0.005) ||
                            (abs(balance.netBalance) > 0.005)
                }
            val filteredExpenses = when (selectedActivityFilter) {
                "Paid by You" -> expenses.filter {
                    (it.paidBy == "You") ||
                            (it.payerContributions.containsKey("You"))
                }

                "Your Share" -> expenses.filter {
                    (it.shares["You"] ?: 0.0) > 0.005
                }

                else -> expenses
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = refreshGroupExpenses,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 92.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Transparent
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF02153A),
                                            Color(0xFF054BFD),
                                            Color(0xFF02153A)
                                        )
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "GROUP OVERVIEW", style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Total expenses",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        "₹${"%.2f".format(groupTotal)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Your total share",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        "₹${"%.2f".format(yourTotalShare)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                "${expenses.size} recorded expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSettlementDetails = !showSettlementDetails
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "SETTLEMENT SUMMARY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    if (showSettlementDetails) "⌃" else "⌄",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            if (showSettlementDetails) {
                                when {
                                    expenses.isEmpty() -> {
                                        Text(
                                            "Add group expenses to calculate balances.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    settlements.isEmpty() -> {
                                        Text(
                                            "All settled!",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Nobody owes anything right now.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    else -> {
                                        Text(
                                            "Suggested payments",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        settlements.forEach { settlement ->

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {

                                                // First line: Payer, receiver and amount
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        GroupMemberIdentity(
                                                            groupId = groupId,
                                                            memberKey = settlement.from
                                                        )

                                                        Text(
                                                            "pays",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )

                                                        GroupMemberIdentity(
                                                            groupId = groupId,
                                                            memberKey = settlement.to
                                                        )
                                                    }

                                                    Text(
                                                        "₹${"%.2f".format(settlement.amount)}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }

                                                // Second line: Equal-width action buttons
                                                if (settlement.from == "You") {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        TextButton(
                                                            onClick = {
                                                                val receiverId =
                                                                    GroupRepository.getMemberUserId(
                                                                        groupId,
                                                                        settlement.to
                                                                    )

                                                                if (receiverId == null) {
                                                                    actionError =
                                                                        "Unable to identify the receiving member."
                                                                } else {
                                                                    scope.launch {
                                                                        GroupSettlementRepository.createSettlement(
                                                                            groupId = groupId,
                                                                            receivedByUserId = receiverId,
                                                                            amount = settlement.amount
                                                                        ).onSuccess {
                                                                            actionError = ""
                                                                            successMessage =
                                                                                "Settlement sent successfully!"

                                                                            GroupSettlementRepository.getSettlements(
                                                                                groupId
                                                                            )
//
                                                                        }.onFailure { error ->
                                                                            actionMessage = ""
                                                                            successMessage = ""

                                                                            actionError =
                                                                                ApiErrorHandler.getErrorMessage(error)
                                                                        }
                                                                    }

                                                                }
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Settle Up", maxLines = 1)
                                                        }

                                                        OutlinedButton(
                                                            onClick = {
                                                                actionError = ""

                                                                // Get the receiving member's details
                                                                val receiver = GroupRepository.getMemberInfo(
                                                                    groupId,
                                                                    settlement.to
                                                                )

                                                                val upiId = receiver?.upiId?.trim()

                                                                if (upiId.isNullOrBlank()) {
                                                                    successMessage =
                                                                        "This member hasn't added a UPI ID yet."
                                                                } else {
                                                                    val amount = String.format(
                                                                        Locale.US,
                                                                        "%.2f",
                                                                        settlement.amount
                                                                    )

                                                                    val upiUri = Uri.Builder()
                                                                        .scheme("upi")
                                                                        .authority("pay")
                                                                        .appendQueryParameter("pa", upiId)
                                                                        .appendQueryParameter(
                                                                            "pn",
                                                                            receiver.fullName.ifBlank { settlement.to }
                                                                        )
                                                                        .appendQueryParameter("am", amount)
                                                                        .appendQueryParameter("cu", "INR")
                                                                        .appendQueryParameter(
                                                                            "tn",
                                                                            "ExpensTrack settlement"
                                                                        )
                                                                        .build()

                                                                    val intent = Intent(
                                                                        Intent.ACTION_VIEW,
                                                                        upiUri
                                                                    )

                                                                    try {
                                                                        context.startActivity(
                                                                            Intent.createChooser(
                                                                                intent,
                                                                                "Choose payment app"
                                                                            )
                                                                        )
                                                                    } catch (_: Exception) {
                                                                        actionError =
                                                                            "No compatible payment app found."
                                                                    }
                                                                }
                                                            },
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Pay", maxLines = 1)
                                                        }
                                                    }
                                                }

                                                if (settlement.to == "You") {
                                                    TextButton(
                                                        onClick = {
                                                            actionError = ""
                                                            actionMessage = ""

                                                            val debtorId =
                                                                GroupRepository.getMemberUserId(
                                                                    groupId,
                                                                    settlement.from
                                                                )

                                                            if (debtorId == null) {
                                                                actionError = "Unable to identify the member."
                                                            } else {
                                                                scope.launch {
                                                                    GroupSettlementRepository.sendPaymentReminder(
                                                                        groupId = groupId,
                                                                        debtorUserId = debtorId
                                                                    ).onSuccess {
                                                                        actionError = ""
                                                                        successMessage =
                                                                            "Payment reminder sent successfully!"
                                                                    }.onFailure {
                                                                        actionMessage = ""
                                                                        successMessage = ""
                                                                        actionError =
                                                                            ApiErrorHandler.getErrorMessage(it)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    ) {
                                                        Text("Remind")
                                                    }
                                                }

                                                if (successMessage.isNotBlank()) {
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color(0xFF2E7D32)
                                                    ) {
                                                        Text(
                                                            text = successMessage,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            modifier = Modifier.padding(14.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                            )
                                        }
                                    }
                                }

                                var showRecordedSettlementDetails by remember {
                                    mutableStateOf(false)
                                }

                                if (recordedSettlements.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                showRecordedSettlementDetails = !showRecordedSettlementDetails
                                            },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "RECORDED SETTLEMENTS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Text(
                                            if (showRecordedSettlementDetails) "⌃" else "⌄",
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    if (showRecordedSettlementDetails) {
                                        recordedSettlements.forEach { settlement ->
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${settlement.paidByName} → ${settlement.receivedByName}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )

                                                    Text(
                                                        settlement.status,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = when (settlement.status) {
                                                            "CONFIRMED" -> MaterialTheme.colorScheme.primary
                                                            "REJECTED" -> MaterialTheme.colorScheme.error
                                                            else -> MaterialTheme.colorScheme.tertiary
                                                        }
                                                    )
                                                }

                                                Column(
                                                    horizontalAlignment = Alignment.End,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        "₹${"%.2f".format(settlement.amount)}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )

                                                    if ((settlement.receivedByUserId == currentUserId) && (settlement.status == "PENDING")) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(
                                                                8.dp
                                                            )
                                                        ) {
                                                            TextButton(
                                                                onClick = {
                                                                    scope.launch {
                                                                        GroupSettlementRepository.confirmSettlement(
                                                                            groupId,
                                                                            settlement.id
                                                                        )
                                                                            .onSuccess {
                                                                                actionError = ""
                                                                                GroupSettlementRepository.getSettlements(
                                                                                    groupId
                                                                                )
                                                                                    .onSuccess {
                                                                                        recordedSettlements =
                                                                                            it
                                                                                    }
                                                                                    .onFailure {
                                                                                        actionError =
                                                                                            ApiErrorHandler.getErrorMessage(
                                                                                                it
                                                                                            )
                                                                                    }
                                                                            }
                                                                            .onFailure {
                                                                                actionError =
                                                                                    ApiErrorHandler.getErrorMessage(
                                                                                        it
                                                                                    )
                                                                            }
                                                                    }
                                                                }
                                                            ) {
                                                                Text("Confirm")
                                                            }

                                                            TextButton(
                                                                onClick = {
                                                                    scope.launch {
                                                                        GroupSettlementRepository.rejectSettlement(
                                                                            groupId,
                                                                            settlement.id
                                                                        )
                                                                            .onSuccess {
                                                                                actionError = ""
                                                                                GroupSettlementRepository.getSettlements(
                                                                                    groupId
                                                                                )
                                                                                    .onSuccess {
                                                                                        recordedSettlements =
                                                                                            it
                                                                                    }
                                                                                    .onFailure {
                                                                                        actionError =
                                                                                            ApiErrorHandler.getErrorMessage(
                                                                                                it
                                                                                            )
                                                                                    }
                                                                            }
                                                                            .onFailure {
                                                                                actionError =
                                                                                    ApiErrorHandler.getErrorMessage(
                                                                                        it
                                                                                    )
                                                                            }
                                                                    }
                                                                },
                                                                colors = ButtonDefaults.textButtonColors(
                                                                    contentColor = MaterialTheme.colorScheme.error
                                                                )
                                                            ) {
                                                                Text("Reject")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        }

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showMemberBalanceDetails = !showMemberBalanceDetails
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "MEMBER-WISE BALANCES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    if (showMemberBalanceDetails) "⌃" else "⌄",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            if (showMemberBalanceDetails) {
                                if (memberBalances.isEmpty() || expenses.isEmpty()) {
                                    Text(
                                        "Add group expenses to see member balances.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    memberBalances.forEach { balance ->
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                GroupMemberIdentity(
                                                    groupId = groupId,
                                                    memberKey = balance.member,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                Text(
                                                    when {
                                                        balance.netBalance > 0.005 -> "Gets back"
                                                        balance.netBalance < -0.005 -> "Owes"
                                                        else -> "Settled"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        balance.netBalance > 0.005 ->
                                                            MaterialTheme.colorScheme.primary

                                                        balance.netBalance < -0.005 ->
                                                            MaterialTheme.colorScheme.error

                                                        else ->
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        "Total paid",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        "₹${"%.2f".format(balance.totalPaid)}",
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }

                                                Column {
                                                    Text(
                                                        "Total share",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        "₹${"%.2f".format(balance.totalShare)}",
                                                        style = MaterialTheme.typography.bodyMedium
                                                    )
                                                }

                                                Column {
                                                    Text(
                                                        "Net balance",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        "₹${"%.2f".format(abs(balance.netBalance))}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = when {
                                                            balance.netBalance > 0.005 ->
                                                                MaterialTheme.colorScheme.primary

                                                            balance.netBalance < -0.005 ->
                                                                MaterialTheme.colorScheme.error

                                                            else ->
                                                                MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (isLoading) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (actionError.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    actionError,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                TextButton(
                                    onClick = { actionError = "" }
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }

                if (actionMessage.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    actionMessage,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                TextButton(
                                    onClick = { actionMessage = "" }
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Group activity",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                "${filteredExpenses.size} expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Paid by You", "Your Share").forEach { filter ->
                                FilterChip(
                                    selected = selectedActivityFilter == filter,
                                    onClick = { selectedActivityFilter = filter },
                                    label = { Text(filter) }
                                )
                            }
                        }
                    }
                }
                if (filteredExpenses.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (expenses.isEmpty()) "No group expenses yet"
                                    else "No expenses found",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    if (expenses.isEmpty())
                                        "Tap + to add the first shared expense"
                                    else
                                        "Try selecting another activity filter.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(
                    items = filteredExpenses,
                    key = { expense -> expense.id }
                ) { expense: GroupExpense ->

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 1.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {

                            // Expense title and total amount
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        expense.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "${expense.shares.size} participants",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    "₹${"%.2f".format(expense.amount)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )

                            // Payer information
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "PAID BY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )

                                if (expense.payerContributions.isNotEmpty()) {
                                    expense.payerContributions.forEach { (payer, contribution) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GroupMemberIdentity(
                                                groupId = groupId,
                                                memberKey = payer,
                                                modifier = Modifier.weight(1f)
                                            )

                                            Text(
                                                "₹${"%.2f".format(contribution)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        GroupMemberIdentity(
                                            groupId = groupId,
                                            memberKey = expense.paidBy,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Date, split method and participants
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "DATE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            SimpleDateFormat(
                                                "dd MMM yyyy",
                                                LocalConfiguration.current.locales[0]
                                            ).format(Date(expense.createdAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "SPLIT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            expense.splitMode.name.lowercase()
                                                .replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "PEOPLE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            expense.shares.size.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            // Individual share breakdown
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "INDIVIDUAL SHARE BREAKDOWN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )

                                expense.shares.forEach { (person, share) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            GroupMemberIdentity(
                                                groupId = groupId,
                                                memberKey = person
                                            )

                                            Text(
                                                if (person == "You") "Your share"
                                                else "Individual share",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            "₹${"%.2f".format(share)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (person == "You")
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                            if (
                                (expense.createdByUserId != null) &&
                                (expense.createdByUserId == currentUserId)
                            ) {
                                // Delete action


                                // Delete action
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                GroupExpenseRepository
                                                    .deleteFromServer(groupId, expense.id)
                                                    .onFailure {
                                                        actionError = it.message
                                                            ?: "Unable to delete expense"
                                                    }
                                            }
                                        }
                                    ) {
                                        Text(
                                            "Delete expense",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        if (showAdd && (group != null)) {
            AddGroupExpenseDialog(
                group = group,
                onDismiss = { showAdd = false }
            ) { request ->
                val result = GroupExpenseRepository.createOnServer(
                    group.id,
                    request
                )

                result.onSuccess {
                    actionError = ""
                }
                    .onFailure { error ->
                        actionError = ApiErrorHandler.getErrorMessage(error)
                    }

                result
            }
        }
    }
}

@Composable
private fun AddGroupExpenseDialog(
    group: ExpenseGroup,
    onDismiss: () -> Unit,
    onSave: suspend (GroupExpenseCreateRequest) -> Result<GroupExpense>
) {
    val people = (listOf("You") + group.members).distinct()
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedPayers by remember {
        mutableStateOf(setOf(people.first()))
    }
    var payerValues by remember {
        mutableStateOf(people.associateWith { "" })
    }
    var mode by remember { mutableStateOf(SplitMode.EQUAL) }
    var selected by remember { mutableStateOf(people.toSet()) }
    var values by remember { mutableStateOf(people.associateWith { "" }) }
    var error by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(value = false) }
    val dialogScope = rememberCoroutineScope()

    val participants = people.filter { it in selected }
    val enteredTotal = participants.sumOf { values[it].orEmpty().toDoubleOrNull() ?: 0.0 }

    val selectedPayerNames = people.filter { it in selectedPayers }

    val payerEnteredTotal = selectedPayerNames.sumOf {
        payerValues[it].orEmpty().toDoubleOrNull() ?: 0.0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add group expense") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = "" },
                    label = { Text("Expense title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = "" },
                    label = { Text("Total amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Paid by", style = MaterialTheme.typography.labelLarge)

                Text(
                    "Select everyone who contributed and enter their actual payment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                people.forEach { person ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = person in selectedPayers,
                            onCheckedChange = { checked ->
                                selectedPayers = if (checked) {
                                    selectedPayers + person
                                } else {
                                    selectedPayers - person
                                }
                                error = ""
                            }
                        )

                        GroupMemberIdentity(
                            groupId = group.id,
                            memberKey = person,
                            modifier = Modifier.weight(1f)
                        )

                        if (person in selectedPayers) {
                            OutlinedTextField(
                                value = payerValues[person].orEmpty(),
                                onValueChange = { value ->
                                    payerValues += (
                                        person to value.filter {
                                            it.isDigit() || it == '.'
                                        }
                                    )
                                    error = ""
                                },
                                label = { Text("₹ Paid") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal
                                ),
                                modifier = Modifier.width(112.dp)
                            )
                        }
                    }
                }

                Text(
                    "Total contributed: ₹${"%.2f".format(payerEnteredTotal)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("Split method", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        SplitMode.EQUAL,
                        SplitMode.CUSTOM,
                        SplitMode.PERCENTAGE
                    ).forEach { option ->
                        val label = when (option) {
                            SplitMode.EQUAL -> "Equal"
                            SplitMode.CUSTOM -> "Custom"
                            SplitMode.PERCENTAGE -> "Percent"
                        }
                        if (mode == option) {
                            Button(
                                onClick = { mode = option; error = "" },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { mode = option; error = "" },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                Text("Participants", style = MaterialTheme.typography.labelLarge)
                if (mode != SplitMode.EQUAL) {
                    Text(
                        if (mode == SplitMode.CUSTOM) "Enter each person's share in rupees. The total must match the expense amount."
                        else "Enter each person's percentage. The total must equal 100%. ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                people.forEach { person ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = person in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + person else selected - person
                                error = ""
                            }
                        )
                        GroupMemberIdentity(
                            groupId = group.id,
                            memberKey = person,
                            modifier = Modifier.weight(1f)
                        )
                        if (mode != SplitMode.EQUAL && person in selected) {
                            OutlinedTextField(
                                value = values[person].orEmpty(),
                                onValueChange = { v: String ->
                                    values += (person to v.filter { it.isDigit() || it == '.' })
                                    error = ""
                                },
                                label = { Text(if (mode == SplitMode.CUSTOM) "₹ share" else "%") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(112.dp)
                            )
                        }
                    }
                }
                if (mode != SplitMode.EQUAL && participants.isNotEmpty()) {
                    val suffix = if (mode == SplitMode.CUSTOM) "₹" else "%"
                    Text(
                        "Entered total: ${"%.2f".format(enteredTotal)}$suffix",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (error.isNotBlank()) Text(
                    error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                val chosen = people.filter { it in selected }
                val rawValues = chosen.associateWith { values[it].orEmpty().toDoubleOrNull() }
                when {
                    title.isBlank() -> error = "Enter an expense title"
                    amount == null || !amount.isFinite() || amount <= 0.0 -> error =
                        "Enter a valid amount"

                    chosen.isEmpty() -> error = "Select at least one participant"

                    selectedPayerNames.isEmpty() ->
                        error = "Select at least one payer"

                    selectedPayerNames.any {
                        val contribution = payerValues[it].orEmpty().toDoubleOrNull()
                        contribution == null || !contribution.isFinite() || contribution <= 0.0
                    } -> error = "Enter a valid contribution for every selected payer"

                    abs(payerEnteredTotal - amount) > 0.005 ->
                        error = "Payer contributions must add up to the total expense amount."

                    mode != SplitMode.EQUAL && rawValues.values.any { it == null || !it.isFinite() || it < 0.0 } -> error =
                        "Enter a valid value for every selected participant"

                    else -> {
                        val entered = rawValues.mapValues { it.value ?: 0.0 }
                        runCatching { calculateShares(amount, chosen, mode, entered, entered) }
                            .onSuccess { _ ->

                                val currentUserId = ProfileRepository.userId.value

                                if (currentUserId == null) {
                                    error = "Please log in again. User ID not found."
                                    return@onSuccess
                                }

                                val payerIds = selectedPayerNames.map { person ->
                                    if (person == "You") {
                                        currentUserId
                                    } else {
                                        GroupRepository.getMemberUserId(group.id, person)
                                    }
                                }

                                if (payerIds.any { it == null }) {
                                    error = "Unable to identify a payer. Refresh the group and try again."
                                    return@onSuccess
                                }

                                val validPayerIds = payerIds.filterNotNull()

                                val payerContributions = selectedPayerNames
                                    .zip(validPayerIds)
                                    .associateBy({ (_, userId) -> userId }) { (person, _) ->
                                        payerValues[person]!!.toDouble()
                                    }

                                val participantIds = chosen.map { person ->
                                    if (person == "You") {
                                        currentUserId
                                    } else {
                                        GroupRepository.getMemberUserId(group.id, person)
                                    }
                                }

                                if (participantIds.any { it == null }) {
                                    error = "Unable to identify a group member. Refresh the group and try again."
                                    return@onSuccess
                                }

                                val validParticipantIds = participantIds.filterNotNull()
                                val participantIdMap = chosen.zip(validParticipantIds).toMap()

                                val splitValues = when (mode) {
                                    SplitMode.EQUAL -> emptyMap()

                                    SplitMode.CUSTOM,
                                    SplitMode.PERCENTAGE ->
                                        chosen.associate { person ->
                                            val userId = participantIdMap[person] ?: return@onSuccess
                                            userId to (entered[person] ?: 0.0)
                                        }
                                }

                                val request = GroupExpenseCreateRequest(
                                    title = title.trim(),
                                    amount = amount,
                                    payerContributions = payerContributions,
                                    participantUserIds = validParticipantIds,
                                    splitMode = mode.name,
                                    splitValues = splitValues
                                )

                                isSaving = true

                                dialogScope.launch {
                                    val result = runCatching {
                                        onSave(request)
                                    }.getOrElse {
                                        Result.failure(it)
                                    }

                                    isSaving = false

                                    result.onSuccess {
                                        onDismiss()
                                    }.onFailure { exception ->
                                        error = ApiErrorHandler.getErrorMessage(exception)
                                    }
                                }
                            }
                            .onFailure {
                                error = when (mode) {
                                    SplitMode.CUSTOM -> "Custom shares must add up to ₹${
                                        "%.2f".format(
                                            amount
                                        )
                                    }."

                                    SplitMode.PERCENTAGE -> "Percentages must add up to 100%."
                                    else -> "Please check the expense details."
                                }
                            }
                    }
                }
            },
                modifier = Modifier,
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save expense", maxLines = 1)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun GroupMemberIdentity(
    groupId: String,
    memberKey: String,
    modifier: Modifier = Modifier
) {
    val name = GroupRepository.getMemberDisplayName(
        groupId,
        memberKey
    )

    Text(
        text = name,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold
    )
}
