package com.financia.app.core.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.financia.app.core.util.AnnualSummary
import com.financia.app.data.model.FinancialTransaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvReportExporter {

    /**
     * Sanitiza células de texto para prevenir CSV / Formula Injection (CWE-1236).
     * Prefixos como '=', '+', '-', '@', '\t' e '\r' são escapados com um apóstrofo (').
     */
    fun sanitizeCsvCell(value: String): String {
        val cleaned = value.replace(";", ",").replace("\n", " ").replace("\r", " ").trim()
        if (cleaned.isNotEmpty()) {
            val firstChar = cleaned[0]
            if (firstChar == '=' || firstChar == '+' || firstChar == '-' || firstChar == '@' || firstChar == '\t') {
                return "'$cleaned"
            }
        }
        return cleaned
    }

    fun exportAndShareCsv(
        context: Context,
        transactions: List<FinancialTransaction>,
        periodLabel: String
    ) {
        val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
        val safePeriod = periodLabel.replace(" ", "_").replace("/", "-")
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(dir, "Relatorio_FinancIA_$safePeriod.csv")

        val csvContent = buildString {
            // UTF-8 BOM para abrir com acentos perfeitos no Excel
            append("\uFEFF")
            appendLine("Data;Descricao;Tipo;Categoria;Valor (R$);Forma de Pagamento;Fixo Mensal;Parcelas;Criado por IA;Observacoes")
            transactions.forEach { tx ->
                val dateStr = dateFormatter.format(Date(tx.dateTimestamp))
                val typeStr = if (tx.isIncome) "Receita" else "Despesa"
                val amountStr = String.format(Locale("pt", "BR"), "%.2f", tx.amount)
                val cleanTitle = sanitizeCsvCell(tx.title)
                val cleanCategory = sanitizeCsvCell(tx.category)
                val cleanPaymentMethod = sanitizeCsvCell(tx.paymentMethod)
                val cleanNotes = sanitizeCsvCell(tx.notes)
                val recurringStr = if (tx.isRecurring) "Sim" else "Não"
                val installmentStr = "${tx.installmentIndex}/${tx.installmentCount}"
                val aiStr = if (tx.createdByAi) "Sim" else "Não"

                appendLine("$dateStr;$cleanTitle;$typeStr;$cleanCategory;$amountStr;$cleanPaymentMethod;$recurringStr;$installmentStr;$aiStr;$cleanNotes")
            }
        }

        csvFile.writeText(csvContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Relatório Financeiro FinancIA - $periodLabel")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Exportar Relatório Excel/CSV ($periodLabel)").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun exportAndShareAnnualCsv(
        context: Context,
        annualSummary: AnnualSummary,
        accountModeLabel: String
    ) {
        val ptBr = Locale("pt", "BR")
        val safeMode = accountModeLabel.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(dir, "Balanco_Anual_${annualSummary.year}_$safeMode.csv")

        val csvContent = buildString {
            append("\uFEFF")
            appendLine("Ano;Conta;Mes;Receitas (R$);Despesas (R$);Saldo (R$)")
            val cleanMode = sanitizeCsvCell(accountModeLabel)
            annualSummary.monthlyRows.forEach { row ->
                val inc = String.format(ptBr, "%.2f", row.income)
                val exp = String.format(ptBr, "%.2f", row.expense)
                val bal = String.format(ptBr, "%.2f", row.balance)
                appendLine("${annualSummary.year};$cleanMode;${sanitizeCsvCell(row.monthLabel)};$inc;$exp;$bal")
            }
            val totalInc = String.format(ptBr, "%.2f", annualSummary.totalIncome)
            val totalExp = String.format(ptBr, "%.2f", annualSummary.totalExpense)
            val totalNet = String.format(ptBr, "%.2f", annualSummary.netSavings)
            appendLine("${annualSummary.year};$cleanMode;TOTAL ANUAL;$totalInc;$totalExp;$totalNet")

            if (annualSummary.topCategories.isNotEmpty()) {
                appendLine()
                appendLine("Categoria;Total Gasto no Ano (R$)")
                annualSummary.topCategories.forEach { (cat, total) ->
                    appendLine("${sanitizeCsvCell(cat)};${String.format(ptBr, "%.2f", total)}")
                }
            }
        }

        csvFile.writeText(csvContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Balanço Anual ${annualSummary.year} FinancIA - $accountModeLabel")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Exportar Balanço Anual CSV (${annualSummary.year})").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
