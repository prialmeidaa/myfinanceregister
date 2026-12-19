package paa.myfinanceregister.services

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.AccountRepository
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
    private val statementRepository: StatementRepository,
    private val accountRepository: AccountRepository
) {
    @Transactional(readOnly = true)
    fun getSummary(): HomeSummary = getSummary(LocalDate.now())

    internal fun getSummary(today: LocalDate): HomeSummary {
        val statements = statementRepository.findAllByOrderByDateDesc()
        val currentMonth = YearMonth.from(today)
        val monthlyStatements = statements.filter { YearMonth.from(it.date) == currentMonth }
        val accounts = accountRepository.findAllByOrderByDescriptionAsc()
        return HomeSummary(
            monthlyStatements.sumAmounts(StatementKind.INCOME),
            monthlyStatements.sumAmounts(StatementKind.EXPENSE),
            calculateAccountBalances(accounts, statements, today)
        )
    }

    private fun List<Statement>.sumAmounts(kind: StatementKind): BigDecimal =
        filter { it.kind == kind }.fold(BigDecimal.ZERO) { total, statement ->
            total + statement.amount.abs()
        }

    private fun calculateAccountBalances(
        accounts: List<Account>,
        statements: List<Statement>,
        today: LocalDate
    ): List<AccountBalanceSummary> {
        val balances = calculateAccountBalancesById(accounts, statements, today)
        return accounts.filter { it.active }.map { account ->
            AccountBalanceSummary(account.description, balances.getValue(requireNotNull(account.id)))
        }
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
