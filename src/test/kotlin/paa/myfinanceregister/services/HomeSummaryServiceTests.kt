package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.domain.repository.AccountBalanceProjection
import paa.myfinanceregister.domain.repository.MonthlyStatementTotalsProjection
import paa.myfinanceregister.domain.repository.StatementRepository
import java.math.BigDecimal
import java.time.LocalDate

class HomeSummaryServiceTests {
    private val statementRepository = Mockito.mock(StatementRepository::class.java)
    private val service = HomeSummaryService(statementRepository)

    @Test
    fun summaryUsesDatabaseAggregatesForMonthlyTotals() {
        val totals = monthlyTotals("120.00", "25.00")
        Mockito.`when`(
            statementRepository.findMonthlyTotals(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 12, 1)
            )
        ).thenReturn(totals)
        Mockito.`when`(statementRepository.findAccountBalancesAsOf(LocalDate.of(2026, 11, 15)))
            .thenReturn(emptyList())

        val summary = service.getSummary(LocalDate.of(2026, 11, 15))

        assertThat(summary.monthlyIncome).isEqualByComparingTo("120.00")
        assertThat(summary.monthlyExpenses).isEqualByComparingTo("25.00")
    }

    @Test
    fun summaryMapsDatabaseAccountBalances() {
        val totals = monthlyTotals("0.00", "0.00")
        val balances = listOf(
            accountBalance("Checking", "35.00"),
            accountBalance("Savings", "35.00")
        )
        Mockito.`when`(
            statementRepository.findMonthlyTotals(
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 12, 1)
            )
        ).thenReturn(totals)
        Mockito.`when`(statementRepository.findAccountBalancesAsOf(LocalDate.of(2026, 11, 15)))
            .thenReturn(balances)

        val summary = service.getSummary(LocalDate.of(2026, 11, 15))

        assertThat(summary.accountBalances).containsExactly(
            AccountBalanceSummary("Checking", BigDecimal("35.00")),
            AccountBalanceSummary("Savings", BigDecimal("35.00"))
        )
    }

    private fun monthlyTotals(income: String, expenses: String) =
        Mockito.mock(MonthlyStatementTotalsProjection::class.java).apply {
            Mockito.`when`(monthlyIncome).thenReturn(BigDecimal(income))
            Mockito.`when`(monthlyExpenses).thenReturn(BigDecimal(expenses))
        }

    private fun accountBalance(description: String, amount: String) =
        Mockito.mock(AccountBalanceProjection::class.java).apply {
            Mockito.`when`(accountDescription).thenReturn(description)
            Mockito.`when`(balance).thenReturn(BigDecimal(amount))
        }
}
