package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.AccountRepository
import paa.myfinanceregister.domain.repository.StatementRepository
import java.math.BigDecimal
import java.time.LocalDate

class HomeSummaryServiceTests {
    private val statementRepository = Mockito.mock(StatementRepository::class.java)
    private val accountRepository = Mockito.mock(AccountRepository::class.java)
    private val service = HomeSummaryService(statementRepository, accountRepository)
    private val checking = Account(1, "Checking")
    private val savings = Account(2, "Savings")

    @Test
    fun monthlyTotalsIncludeCurrentMonthIncomeAndExpensesButExcludeTransfers() {
        val statements = listOf(
            statement("Income", "100.00", StatementKind.INCOME, LocalDate.of(2026, 11, 1)),
            statement("Expense", "-25.00", StatementKind.EXPENSE, LocalDate.of(2026, 11, 2)),
            statement("Transfer", "50.00", StatementKind.TRANSFER, LocalDate.of(2026, 11, 3), savings),
            statement("Future income", "20.00", StatementKind.INCOME, LocalDate.of(2026, 11, 20)),
            statement("Previous month", "80.00", StatementKind.INCOME, LocalDate.of(2026, 10, 31))
        )
        Mockito.`when`(statementRepository.findAllByOrderByDateDesc()).thenReturn(statements)
        Mockito.`when`(accountRepository.findAllByOrderByDescriptionAsc()).thenReturn(listOf(checking, savings))

        val summary = service.getSummary(LocalDate.of(2026, 11, 15))

        assertThat(summary.monthlyIncome).isEqualByComparingTo("120.00")
        assertThat(summary.monthlyExpenses).isEqualByComparingTo("25.00")
    }

    @Test
    fun accountBalancesIncludeTransfersAndExcludeMovementsAfterToday() {
        val statements = listOf(
            statement("Starting income", "100.00", StatementKind.INCOME, LocalDate.of(2026, 10, 31)),
            statement("Expense", "-25.00", StatementKind.EXPENSE, LocalDate.of(2026, 11, 1)),
            statement("Transfer", "40.00", StatementKind.TRANSFER, LocalDate.of(2026, 11, 10), savings),
            statement(
                "Savings expense",
                "-5.00",
                StatementKind.EXPENSE,
                LocalDate.of(2026, 11, 12),
                account = savings
            ),
            statement("Future income", "500.00", StatementKind.INCOME, LocalDate.of(2026, 11, 16))
        )
        Mockito.`when`(statementRepository.findAllByOrderByDateDesc()).thenReturn(statements)
        Mockito.`when`(accountRepository.findAllByOrderByDescriptionAsc())
            .thenReturn(listOf(checking, savings, Account(3, "Wallet", active = false)))

        val summary = service.getSummary(LocalDate.of(2026, 11, 15))

        assertThat(summary.accountBalances).containsExactly(
            AccountBalanceSummary("Checking", BigDecimal("35.00")),
            AccountBalanceSummary("Savings", BigDecimal("35.00")),
            AccountBalanceSummary("Wallet", BigDecimal.ZERO)
        )
    }

    private fun statement(
        description: String,
        amount: String,
        kind: StatementKind,
        date: LocalDate,
        destination: Account? = null,
        account: Account = checking
    ) = Statement(
        date = date,
        description = description,
        account = account,
        destinationAccount = destination,
        amount = BigDecimal(amount),
        kind = kind
    )
}
