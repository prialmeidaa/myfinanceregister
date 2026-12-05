package paa.myfinanceregister.services

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

internal data class StatementCsvImportEntry(
    val row: StatementCsvRow,
    val destinationAccount: String? = null
) {
    val isTransfer: Boolean
        get() = row.category.equals(TRANSFER_CATEGORY, ignoreCase = true)

    companion object {
        const val TRANSFER_CATEGORY = "Transferência"
    }
}

internal object StatementCsvTransferPairer {
    fun pair(rows: List<StatementCsvRow>): List<StatementCsvImportEntry> {
        val transferRows = rows.withIndex().filter { it.value.isTransfer() }
        val destinations = mutableMapOf<Int, String>()
        transferRows.groupBy { it.value.transferKey() }.values.forEach {
            destinations.putAll(pairTransferGroup(it))
        }
        return rows.mapIndexedNotNull { index, row ->
            when {
                !row.isTransfer() -> StatementCsvImportEntry(row)
                index in destinations -> StatementCsvImportEntry(row, destinations.getValue(index))
                else -> null
            }
        }
    }

    private fun pairTransferGroup(rows: List<IndexedValue<StatementCsvRow>>): Map<Int, String> {
        val debits = rows.filter { it.value.amount.signum() < 0 }
        val credits = rows.filter { it.value.amount.signum() > 0 }.toMutableList()
        require(debits.size == credits.size && debits.isNotEmpty()) {
            "Each Transferência requires matching debit and credit rows"
        }
        return debits.associate { debit ->
            val credit = credits.firstOrNull {
                normalize(it.value.account) != normalize(debit.value.account)
            } ?: throw IllegalArgumentException("Transferência requires different source and destination accounts")
            credits.remove(credit)
            debit.index to credit.value.account
        }
    }

    private fun StatementCsvRow.isTransfer() =
        category.equals(StatementCsvImportEntry.TRANSFER_CATEGORY, ignoreCase = true)

    private fun StatementCsvRow.transferKey() =
        TransferKey(date, normalize(description), amount.abs())

    private fun normalize(value: String) = value.trim().lowercase(Locale.ROOT)

    private data class TransferKey(val date: LocalDate, val description: String, val amount: BigDecimal)
}
