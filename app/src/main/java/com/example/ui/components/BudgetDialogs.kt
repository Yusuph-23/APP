package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MonthlyBudgetEntity
import com.example.domain.DateUtils
import com.example.domain.MoneyFormatters
import com.example.domain.SupportedCurrencies
import com.example.ui.theme.MonetaryMediumStyle

@Composable
fun BudgetAmountDialog(
    yearMonth: String,
    category: String,
    currentLimitCents: Long?,
    currencyCode: String,
    onSave: (limitCents: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val isOverall = category == MonthlyBudgetEntity.CATEGORY_OVERALL
    var input by remember(category, currentLimitCents) {
        mutableStateOf(
            if (currentLimitCents != null && currentLimitCents > 0L) {
                MoneyFormatters.centsToInputString(currentLimitCents)
            } else ""
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isOverall) {
                    "Monthly Spending Limit"
                } else {
                    "$category Budget"
                }
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "For ${DateUtils.formatYearMonthFull(yearMonth)}. Set to 0 or clear to remove.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            input = filtered
                            errorText = null
                        }
                    },
                    label = { Text("Budget Target ($currencyCode)") },
                    prefix = {
                        Text(
                            text = SupportedCurrencies.symbolFor(currencyCode),
                            style = MonetaryMediumStyle
                        )
                    },
                    textStyle = MonetaryMediumStyle,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_amount_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = input.trim()
                    if (trimmed.isEmpty() || trimmed == "0" || trimmed == "0.0" || trimmed == "0.00") {
                        onSave(0L)
                        onDismiss()
                    } else {
                        val cents = MoneyFormatters.parseAmountToCents(trimmed)
                        if (cents == null) {
                            errorText = "Enter a valid amount"
                        } else {
                            onSave(cents)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_budget_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddCustomSourceDialog(
    title: String,
    placeholder: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    if (it.length <= 32) {
                        name = it
                        error = null
                    }
                },
                label = { Text("Name") },
                placeholder = { Text(placeholder) },
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_source_name_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleaned = name.trim()
                    if (cleaned.length < 2) {
                        error = "Enter at least 2 characters"
                    } else {
                        onConfirm(cleaned)
                    }
                },
                modifier = Modifier.testTag("confirm_custom_source_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
