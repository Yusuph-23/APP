package com.example.domain

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.io.File
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class ExportScope(val label: String) {
    SELECTED_MONTH("Selected Month"),
    LAST_3_MONTHS("Last 3 Months"),
    LAST_12_MONTHS("Last 12 Months"),
    ALL_TIME("All Time")
}

object CsvReportExporter {

    fun buildCsvContent(
        transactions: List<TransactionEntity>,
        currencyCode: String,
        scopeTitle: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Time,Month,Type,Category_Or_Source,Account_Origin,Amount_$currencyCode,Note")

        var totalEarningsCents = 0L
        var totalExpensesCents = 0L

        transactions.forEach { tx ->
            if (tx.type == TransactionType.INCOME) {
                totalEarningsCents += tx.amountCents
            } else {
                totalExpensesCents += tx.amountCents
            }
            val signedAmount = if (tx.type == TransactionType.INCOME) {
                tx.amountCents / 100.0
            } else {
                -(tx.amountCents / 100.0)
            }
            val amountStr = String.format(Locale.US, "%.2f", signedAmount)
            val row = listOf(
                DateUtils.formatIsoDate(tx.timestampMillis),
                DateUtils.formatTime(tx.timestampMillis),
                tx.yearMonth,
                tx.type.name,
                escapeCsvText(tx.categoryOrSource),
                escapeCsvText(tx.accountOrigin),
                amountStr,
                escapeCsvText(tx.note)
            ).joinToString(",")
            sb.appendLine(row)
        }

        val netCents = totalEarningsCents - totalExpensesCents
        sb.appendLine()
        sb.appendLine("Summary Scope,${escapeCsvText(scopeTitle)},,,,,,")
        sb.appendLine("Total Earnings,$currencyCode,${String.format(Locale.US, "%.2f", totalEarningsCents / 100.0)},,,,,")
        sb.appendLine("Total Expenses,$currencyCode,${String.format(Locale.US, "%.2f", totalExpensesCents / 100.0)},,,,,")
        sb.appendLine("Net Balance,$currencyCode,${String.format(Locale.US, "%.2f", netCents / 100.0)},,,,,")

        return sb.toString()
    }

    fun writeCsvToStream(outputStream: OutputStream, csvContent: String) {
        outputStream.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            writer.write(csvContent)
        }
    }

    fun createShareableCsvUri(
        context: Context,
        fileName: String,
        csvContent: String
    ): Uri {
        val reportsDir = File(context.cacheDir, "reports").apply {
            if (!exists()) mkdirs()
        }
        // Clean up older temporary report files to keep cache tidy
        reportsDir.listFiles()?.forEach { file ->
            if (System.currentTimeMillis() - file.lastModified() > 24 * 60 * 60 * 1000L) {
                file.delete()
            }
        }
        val safeFileName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val reportFile = File(reportsDir, safeFileName)
        reportFile.writeText(csvContent, StandardCharsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            reportFile
        )
    }

    internal fun escapeCsvText(raw: String): String {
        val sanitized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = sanitized.contains(',') ||
            sanitized.contains('"') ||
            sanitized.contains('\n') ||
            sanitized.contains('\r')
        return if (needsQuotes) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}
