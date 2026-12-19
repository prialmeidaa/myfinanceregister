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
    val totalType: StatementTotalType? = null,
    val consolidated: Boolean = false,
    val consolidationTarget: Statement? = statement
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
        selectedAccountIds: Set<Long>? = null,
        balanceHistory: List<Statement>? = null
    ): List<StatementGridRow> {
        val entries = statements.flatMap { StatementLedgerEntryFactory.create(it, selectedAccountIds) }
        val entriesByMonth = entries.groupBy { YearMonth.from(it.date) }.toSortedMap()
        if (balanceHistory == null) {
            val runningTotals = runningTotalsByDate(entries)
            return entriesByMonth.values.flatMap { rowsForMonth(it, runningTotals) }
        }
        val historyEntries = balanceHistory.filterByAccount(selectedAccountIds).flatMap {
            StatementLedgerEntryFactory.create(it, selectedAccountIds)
        }
        return entriesByMonth.map { (month, monthEntries) ->
            val openingBalance = historyEntries
                .filter { it.date.isBefore(month.atDay(1)) }
                .sumAmounts()
            rowsForMonth(monthEntries, runningTotalsByDate(monthEntries, openingBalance))
        }.flatten()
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

    private fun runningTotalsByDate(
        entries: List<StatementLedgerEntry>,
        openingBalance: BigDecimal = BigDecimal.ZERO
    ): Map<LocalDate, BigDecimal> {
        var runningTotal = openingBalance
        return entries.groupBy { it.date }.toSortedMap().mapValues { (_, dayEntries) ->
            runningTotal += dayEntries.sumAmounts()
            runningTotal
        }
    }

    private fun List<StatementLedgerEntry>.sumAmounts(): BigDecimal =
        fold(BigDecimal.ZERO) { total, entry -> total + entry.row.amount }

    private fun List<Statement>.filterByAccount(selectedAccountIds: Set<Long>?): List<Statement> {
        if (selectedAccountIds == null) return this
        return filter {
            it.account.id in selectedAccountIds || it.destinationAccount?.id in selectedAccountIds
        }
    }
}
