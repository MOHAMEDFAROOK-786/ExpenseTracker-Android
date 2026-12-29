package com.example.expensetrackerandroidapp.ui.screens.transactions

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.CategoryRepository
import com.example.expensetrackerandroidapp.data.RemoteTransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionRepository
import com.example.expensetrackerandroidapp.data.TransactionType
import com.example.expensetrackerandroidapp.data.remote.TransactionRequest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler

private val PrimaryBlue = Color(0xFF2563EB)
private val PaymentMethods = listOf("Cash", "UPI", "Debit Card", "Credit Card", "Bank Transfer")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    type: TransactionType,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val allCategories by CategoryRepository.categories.collectAsState()
    val availableCategories = remember(allCategories, type) {
        allCategories.filter { it.type == type }.map { it.name }
    }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (type == TransactionType.INCOME) "Salary" else "Food & Grocery") }
    var payment by remember { mutableStateOf(PaymentMethods.first()) }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(dateFormat.format(Calendar.getInstance().time)) }

    LaunchedEffect(availableCategories) {
        if (category !in availableCategories && availableCategories.isNotEmpty()) {
            category = availableCategories.first()
        }
    }

    var categoryExpanded by remember { mutableStateOf(false) }
    var paymentExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (type == TransactionType.EXPENSE) "Add Expense" else "Add Income",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    val parsedAmount = amount.toDoubleOrNull()

                    error = when {
                        title.isBlank() -> "Please enter a title"
                        parsedAmount == null || parsedAmount <= 0.0 ->
                            "Please enter a valid amount"
                        parsedAmount > 100000000.0 ->
                            "Please enter a valid amount"
                        else -> null
                    }

                    if (error == null && !isSaving) {
                        scope.launch {
                            isSaving = true

                            try {
                                val parsedDate = dateFormat.parse(date)

                                if (parsedDate == null) {
                                    error = "Invalid transaction date"
                                    return@launch
                                }

                                val serverDate = SimpleDateFormat(
                                    "yyyy-MM-dd",
                                    Locale.US
                                ).format(parsedDate)

                                val request = TransactionRequest(
                                    title = title.trim(),
                                    amount = parsedAmount!!,
                                    category = category,
                                    type = type.name,
                                    note = note.trim().ifBlank { null },
                                    transactionDate = serverDate
                                )

                                val result = RemoteTransactionRepository
                                    .createTransaction(context, request)

                                result.onSuccess {
                                    // Keep local repository updated after server success.
                                    TransactionRepository.add(
                                        title = title.trim(),
                                        category = category,
                                        date = date,
                                        amount = parsedAmount,
                                        type = type,
                                        paymentMethod = payment,
                                        note = note.trim()
                                    )

                                    error = null
                                    onSaved()
                                }

                                result.onFailure { exception ->
                                    error = ApiErrorHandler.getErrorMessage(exception)
                                }

                            } catch (e: Exception) {
                                error = e.message ?: "Something went wrong"
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
            ) {
                Text(
                    if (isSaving) "Saving..."
                    else if (type == TransactionType.EXPENSE)
                        "Save Expense"
                    else
                        "Save Income",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Text(
                if (type == TransactionType.EXPENSE) "Expense details" else "Income details",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            OutlinedTextField(
                value = title,
                onValueChange = { newTitle: String ->
                    title = newTitle
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (type == TransactionType.EXPENSE) "Expense title" else "Income source") },
                placeholder = { Text("e.g. Grocery shopping") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { input: String ->
                    amount = input.filter { c: Char -> c.isDigit() || c == '.' }
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount (₹)") },
                placeholder = { Text("0.00") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { _: String -> },
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    availableCategories.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                category = item
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val c = Calendar.getInstance()
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                c.set(y, m, d)
                                date = dateFormat.format(c.time)
                            },
                            c.get(Calendar.YEAR),
                            c.get(Calendar.MONTH),
                            c.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
            ) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { _: String -> },
                    readOnly = true,
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Date") },
                    trailingIcon = { Text("▦", modifier = Modifier.padding(end = 14.dp)) },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            ExposedDropdownMenuBox(
                expanded = paymentExpanded,
                onExpandedChange = { paymentExpanded = !paymentExpanded }
            ) {
                OutlinedTextField(
                    value = payment,
                    onValueChange = { _: String -> },
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    label = { Text("Payment method") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentExpanded) },
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = paymentExpanded,
                    onDismissRequest = { paymentExpanded = false }
                ) {
                    PaymentMethods.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                payment = item
                                paymentExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { newNote: String -> note = newNote },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Notes (optional)") },
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            error?.let { errText ->
                Text(
                    text = errText,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
            }

            Text(
                "Your transaction will be saved securely to your account.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}
