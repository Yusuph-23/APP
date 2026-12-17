package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.domain.DateUtils
import com.example.domain.MoneyFormatters
import com.example.domain.SupportedCurrencies
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.MonetaryMediumStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    editingTransaction: TransactionEntity?,
    initialType: TransactionType,
    currencyCode: String,
    incomeSources: List<String>,
    expenseCategories: List<String>,
    accountOrigins: List<String>,
    onSave: (
        existingId: Long?,
        type: TransactionType,
        amountCents: Long,
        categoryOrSource: String,
        accountOrigin: String,
        note: String,
        timestampMillis: Long
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)?,
    onAddCustomSource: (name: String, type: TransactionType, isAccountOrigin: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledgerColors = LocalLedgerColors.current

    var selectedType by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.type ?: initialType)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            if (editingTransaction != null) {
                MoneyFormatters.centsToInputString(editingTransaction.amountCents)
            } else ""
        )
    }
    val activeCategoryList = if (selectedType == TransactionType.INCOME) {
        incomeSources
    } else {
        expenseCategories
    }
    var selectedCategory by remember(editingTransaction, selectedType) {
        mutableStateOf(
            editingTransaction?.takeIf { it.type == selectedType }?.categoryOrSource
                ?: activeCategoryList.firstOrNull().orEmpty()
        )
    }
    var selectedOrigin by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.accountOrigin ?: accountOrigins.firstOrNull() ?: "Main Checking"
        )
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note.orEmpty())
    }
    var timestampMillis by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.timestampMillis ?: System.currentTimeMillis())
    }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var addSourceDialogMode by remember { mutableStateOf<Boolean?>(null) } // null = closed, false = category/source, true = origin

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = timestampMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { chosenUtc ->
                            timestampMillis = chosenUtc
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    addSourceDialogMode?.let { isOrigin ->
        AddCustomSourceDialog(
            title = if (isOrigin) {
                "Add Money Account / Origin"
            } else if (selectedType == TransactionType.INCOME) {
                "Add Earning Source"
            } else {
                "Add Expense Category"
            },
            placeholder = if (isOrigin) "e.g., Brokerage, Petty Cash" else if (selectedType == TransactionType.INCOME) "e.g., Royalties" else "e.g., Pet Care",
            onConfirm = { newName ->
                onAddCustomSource(newName, selectedType, isOrigin)
                if (isOrigin) {
                    selectedOrigin = newName
                } else {
                    selectedCategory = newName
                }
                addSourceDialogMode = null
            },
            onDismiss = { addSourceDialogMode = null }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = if (editingTransaction != null) "Edit Entry" else "Record Entry",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Type Switcher: Earning vs Expense
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypeToggleButton(
                    label = "Earning",
                    icon = Icons.Filled.TrendingUp,
                    selected = selectedType == TransactionType.INCOME,
                    activeColor = ledgerColors.income,
                    activeContainer = ledgerColors.incomeContainer,
                    onClick = {
                        selectedType = TransactionType.INCOME
                        if (!incomeSources.contains(selectedCategory)) {
                            selectedCategory = incomeSources.firstOrNull().orEmpty()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_income_button")
                )
                TypeToggleButton(
                    label = "Expense",
                    icon = Icons.Filled.TrendingDown,
                    selected = selectedType == TransactionType.EXPENSE,
                    activeColor = ledgerColors.expense,
                    activeContainer = ledgerColors.expenseContainer,
                    onClick = {
                        selectedType = TransactionType.EXPENSE
                        if (!expenseCategories.contains(selectedCategory)) {
                            selectedCategory = expenseCategories.firstOrNull().orEmpty()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_expense_button")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        amountText = filtered
                        amountError = null
                    }
                },
                label = { Text("Amount ($currencyCode)") },
                prefix = {
                    Text(
                        text = SupportedCurrencies.symbolFor(currencyCode),
                        style = MonetaryMediumStyle
                    )
                },
                textStyle = MonetaryMediumStyle,
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Category / Earning Source Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedType == TransactionType.INCOME) "Earning Source" else "Expense Category",
                    style = MaterialTheme.typography.titleSmall
                )
                TextButton(
                    onClick = { addSourceDialogMode = false },
                    modifier = Modifier.testTag("add_custom_category_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                activeCategoryList.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (selectedType == TransactionType.INCOME) {
                                ledgerColors.incomeContainer
                            } else {
                                ledgerColors.expenseContainer
                            }
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Account / Money Origin Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account / Origin",
                    style = MaterialTheme.typography.titleSmall
                )
                TextButton(
                    onClick = { addSourceDialogMode = true },
                    modifier = Modifier.testTag("add_custom_origin_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                accountOrigins.forEach { origin ->
                    FilterChip(
                        selected = selectedOrigin == origin,
                        onClick = { selectedOrigin = origin },
                        label = { Text(origin) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Date & Note
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("date_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Date: ${DateUtils.formatDateShort(timestampMillis)}")
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 160) noteText = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., Client invoice #42, Weekly market") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input")
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (editingTransaction != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(editingTransaction)
                            onDismiss()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete")
                    }
                }

                Button(
                    onClick = {
                        val cents = MoneyFormatters.parseAmountToCents(amountText)
                        if (cents == null) {
                            amountError = "Enter a valid positive amount"
                            return@Button
                        }
                        onSave(
                            editingTransaction?.id,
                            selectedType,
                            cents,
                            selectedCategory.ifBlank { "Other" },
                            selectedOrigin.ifBlank { "Main Checking" },
                            noteText,
                            timestampMillis
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_transaction_button")
                ) {
                    Text(if (editingTransaction != null) "Update Entry" else "Save to Encrypted Vault")
                }
            }
        }
    }
}

@Composable
private fun TypeToggleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    activeContainer: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
