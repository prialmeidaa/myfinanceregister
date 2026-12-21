package paa.myfinanceregister.domain.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.transaction.annotation.Transactional
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import java.math.BigDecimal
import java.time.LocalDate

@SpringBootTest
@Transactional
class StatementAggregateRepositoryTests @Autowired constructor(
    private val repository: StatementRepository,
    private val accountRepository: AccountRepository
) {
    @Test
    fun aggregatesMonthlyTotalsAndAccountBalancesInTheDatabase() {
        repository.deleteAll()
        repository.flush()
        accountRepository.deleteAll()
        accountRepository.flush()

        val checking = accountRepository.save(Account(description = "Checking"))
        val savings = accountRepository.save(Account(description = "Savings"))
        accountRepository.save(Account(description = "Inactive", active = false))
        repository.save(createMovement(checking, LocalDate.of(2026, 10, 31), "30.00", StatementKind.INCOME))
        repository.save(createMovement(checking, LocalDate.of(2026, 11, 1), "100.00", StatementKind.INCOME))
        repository.save(createMovement(checking, LocalDate.of(2026, 11, 2), "-25.00", StatementKind.EXPENSE))
        repository.save(
            createMovement(checking, LocalDate.of(2026, 11, 10), "40.00", StatementKind.TRANSFER, savings)
        )
        repository.save(createMovement(savings, LocalDate.of(2026, 11, 12), "-5.00", StatementKind.EXPENSE))
        repository.save(createMovement(checking, LocalDate.of(2026, 11, 16), "500.00", StatementKind.INCOME))

        val monthlyTotals = repository.findMonthlyTotals(
            LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 12, 1)
        )
        val accountBalances = repository.findAccountBalancesAsOf(LocalDate.of(2026, 11, 15))

        assertThat(monthlyTotals.monthlyIncome).isEqualByComparingTo("600.00")
        assertThat(monthlyTotals.monthlyExpenses).isEqualByComparingTo("30.00")
        assertThat(accountBalances.map { it.accountDescription }).containsExactly("Checking", "Savings")
        assertThat(accountBalances.map { it.balance })
            .containsExactly(BigDecimal("65.00"), BigDecimal("35.00"))
    }

    private fun createMovement(
        account: Account,
        date: LocalDate,
        amount: String,
        kind: StatementKind,
        destination: Account? = null
    ) = Statement(
        date = date,
        description = "Movement",
        category = null,
        account = account,
        destinationAccount = destination,
        amount = BigDecimal(amount),
        kind = kind
    )
}
