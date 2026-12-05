package paa.myfinanceregister.ui.views

import paa.myfinanceregister.domain.model.Statement
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val BRAZILIAN_LOCALE = Locale.forLanguageTag("pt-BR")

data class StatementGridRow(
    val date: String,
    val description: String,
    val category: String,
    val account: String,
    val amount: BigDecimal,
    val statement: Statement? = null,
    val totalType: StatementTotalType? = null
)

enum class StatementTotalType {
    DAILY
}

object StatementGridRowFactory {
    fun formatAmount(amount: BigDecimal): String =
        (if (amount.signum() > 0) "+" else "") + NumberFormat.getNumberInstance(BRAZILIAN_LOCALE).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(amount)

    fun create(
        statements: List<Statement>,
        selectedAccountIds: Set<Long>? = null
    ): List<StatementGridRow> {
        val entries = statements.flatMap { StatementLedgerEntryFactory.create(it, selectedAccountIds) }
        val runningTotals = runningTotalsByDate(entries)
        return entries.groupBy { YearMonth.from(it.date) }
            .toSortedMap()
            .values.flatMap { monthEntries -> rowsForMonth(monthEntries, runningTotals) }
    }

    private fun rowsForMonth(
        entries: List<StatementLedgerEntry>,
        runningTotals: Map<LocalDate, BigDecimal>
    ): List<StatementGridRow> =
        buildList {
            val entriesByDate = entries.groupBy { it.date }
            entriesByDate.toSortedMap().forEach { (date, dayEntries) ->
                dayEntries.forEach { add(it.row) }
                add(
                    StatementGridRow(
                        "", "", "", "Daily balance", runningTotals.getValue(date),
                        totalType = StatementTotalType.DAILY
                    )
                )
            }
        }

    private fun runningTotalsByDate(entries: List<StatementLedgerEntry>): Map<LocalDate, BigDecimal> {
        var runningTotal = BigDecimal.ZERO
        return entries.groupBy { it.date }.toSortedMap().mapValues { (_, dayEntries) ->
            runningTotal += dayEntries.sumAmounts()
            runningTotal
        }
    }

    private fun List<StatementLedgerEntry>.sumAmounts(): BigDecimal =
        fold(BigDecimal.ZERO) { total, entry -> total + entry.row.amount }
}
