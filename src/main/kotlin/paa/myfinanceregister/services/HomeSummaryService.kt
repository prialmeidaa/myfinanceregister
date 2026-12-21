package paa.myfinanceregister.services

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.StatementRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

data class AccountBalanceSummary(
    val accountDescription: String,
    val balance: BigDecimal
)

data class HomeSummary(
    val monthlyIncome: BigDecimal,
    val monthlyExpenses: BigDecimal,
    val accountBalances: List<AccountBalanceSummary>
)

@Service
class HomeSummaryService(
    private val statementRepository: StatementRepository
) {
    @Transactional(readOnly = true)
    fun getSummary(): HomeSummary = getSummary(LocalDate.now())

    internal fun getSummary(today: LocalDate): HomeSummary {
        val currentMonth = YearMonth.from(today)
        val monthlyTotals = statementRepository.findMonthlyTotals(
            currentMonth.atDay(1),
            currentMonth.plusMonths(1).atDay(1)
        )
        return HomeSummary(
            monthlyTotals.monthlyIncome,
            monthlyTotals.monthlyExpenses,
            statementRepository.findAccountBalancesAsOf(today).map {
                AccountBalanceSummary(it.accountDescription, it.balance)
            }
        )
    }

    internal fun calculateAccountBalancesById(
        accounts: List<Account>,
        statements: List<Statement>,
        today: LocalDate
    ): Map<Long, BigDecimal> {
        val balances = accounts.associate { requireNotNull(it.id) to BigDecimal.ZERO }.toMutableMap()
        statements.filter { !it.date.isAfter(today) }.forEach { statement ->
            statement.applyToBalances(balances)
        }
        return balances
    }

    private fun Statement.applyToBalances(balances: MutableMap<Long, BigDecimal>) {
        if (kind == StatementKind.TRANSFER) {
            balances.add(account, amount.abs().negate())
            balances.add(requireNotNull(destinationAccount), amount.abs())
            return
        }
        balances.add(account, amount)
    }

    private fun MutableMap<Long, BigDecimal>.add(account: Account, amount: BigDecimal) {
        val accountId = requireNotNull(account.id)
        this[accountId] = getValue(accountId) + amount
    }
}
