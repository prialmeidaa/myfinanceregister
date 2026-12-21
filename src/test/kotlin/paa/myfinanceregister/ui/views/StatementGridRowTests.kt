package paa.myfinanceregister.ui.views

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import java.math.BigDecimal
import java.time.LocalDate

class StatementGridRowTests {
    @Test
    fun selectedAccountBalanceIncludesOnlyItsTransferEntry() {
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val transfer = Statement(
            date = LocalDate.of(2026, 10, 5),
            description = "Savings",
            account = checking,
            destinationAccount = savings,
            amount = BigDecimal("50.00"),
            kind = StatementKind.TRANSFER
        )

        val rows = StatementGridRowFactory.create(listOf(transfer), setOf(checking.id!!))

        assertThat(rows.filter { it.totalType == null }.map { it.account }).containsExactly("Checking")
        assertThat(rows.single { it.totalType == StatementTotalType.DAILY }.amount)
            .isEqualByComparingTo("-50.00")
    }

    @Test
    fun consolidatedTransferMarksBothAccountRows() {
        val transfer = Statement(
            date = LocalDate.of(2026, 10, 5),
            description = "Savings",
            account = Account(1, "Checking"),
            destinationAccount = Account(2, "Savings"),
            amount = BigDecimal("50.00"),
            kind = StatementKind.TRANSFER,
            consolidated = true
        )

        val rows = StatementGridRowFactory.create(listOf(transfer))

        assertThat(rows.filter { it.totalType == null }.map { it.consolidated })
            .containsExactly(true, true)
        assertThat(rows.filter { it.totalType == null }.map { it.consolidationTarget })
            .containsExactly(transfer, transfer)
    }
}
