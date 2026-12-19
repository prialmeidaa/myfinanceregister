package paa.myfinanceregister.ui.views

import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")

internal data class StatementLedgerEntry(val date: LocalDate, val row: StatementGridRow)

internal object StatementLedgerEntryFactory {
    fun create(statement: Statement, selectedAccountIds: Set<Long>?): List<StatementLedgerEntry> {
        if (statement.kind == StatementKind.TRANSFER) {
            return statement.toTransferEntries(selectedAccountIds)
        }
        return listOf(statement.toLedgerEntry(
            statement.account,
            statement.category?.description.orEmpty(),
            statement.amount,
            statement
        ))
    }

    private fun Statement.toTransferEntries(selectedAccountIds: Set<Long>?): List<StatementLedgerEntry> {
        val destination = requireNotNull(destinationAccount) { "Transfer destination account is required" }
        val transferAmount = amount.abs()
        val originSelected = account.isSelectedIn(selectedAccountIds)
        return buildList {
            if (originSelected) {
                add(toLedgerEntry(
                    account,
                    "Transfer",
                    transferAmount.negate(),
                    this@toTransferEntries,
                    this@toTransferEntries.consolidated
                ))
            }
            if (destination.isSelectedIn(selectedAccountIds)) {
                val destinationStatement = if (originSelected) null else this@toTransferEntries
                add(toLedgerEntry(
                    destination,
                    "Transfer",
                    transferAmount,
                    destinationStatement,
                    this@toTransferEntries.consolidated,
                    this@toTransferEntries
                ))
            }
        }
    }

    private fun Statement.toLedgerEntry(
        account: Account,
        categoryDescription: String,
        amount: BigDecimal,
        statement: Statement?,
        consolidated: Boolean = statement?.consolidated == true,
        consolidationTarget: Statement? = statement
    ) = StatementLedgerEntry(
        date,
        StatementGridRow(
            date.format(DATE_FORMATTER),
            description,
            categoryDescription,
            account.description,
            amount,
            statement,
            consolidated = consolidated,
            consolidationTarget = consolidationTarget
        )
    )

    private fun Account.isSelectedIn(selectedAccountIds: Set<Long>?): Boolean =
        selectedAccountIds == null || id?.let(selectedAccountIds::contains) == true
}
