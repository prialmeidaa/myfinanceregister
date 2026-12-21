package paa.myfinanceregister.domain.repository

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import paa.myfinanceregister.domain.model.Statement
import java.math.BigDecimal
import java.time.LocalDate

interface StatementRepository : JpaRepository<Statement, Long> {
    @EntityGraph(attributePaths = ["category", "account", "destinationAccount"])
    fun findAllByOrderByDateDesc(): List<Statement>

    @Query(
        value = """
            SELECT
                COALESCE(SUM(CASE WHEN kind = 'INCOME' THEN ABS(amount) ELSE 0 END), 0) AS "monthlyIncome",
                COALESCE(SUM(CASE WHEN kind = 'EXPENSE' THEN ABS(amount) ELSE 0 END), 0) AS "monthlyExpenses"
            FROM statement
            WHERE date >= :startDate AND date < :endDateExclusive
        """,
        nativeQuery = true
    )
    fun findMonthlyTotals(
        @Param("startDate") startDate: LocalDate,
        @Param("endDateExclusive") endDateExclusive: LocalDate
    ): MonthlyStatementTotalsProjection

    @Query(
        value = """
            SELECT account.description AS "accountDescription",
                COALESCE(SUM(movement.balance_amount), 0) AS "balance"
            FROM account
            LEFT JOIN (
                SELECT account_id,
                    CASE WHEN kind = 'TRANSFER' THEN -ABS(amount) ELSE amount END AS balance_amount
                FROM statement
                WHERE date <= :asOfDate
                UNION ALL
                SELECT destination_account_id AS account_id, ABS(amount) AS balance_amount
                FROM statement
                WHERE kind = 'TRANSFER' AND date <= :asOfDate
            ) movement ON movement.account_id = account.id
            WHERE account.active = true
            GROUP BY account.id, account.description
            ORDER BY account.description
        """,
        nativeQuery = true
    )
    fun findAccountBalancesAsOf(@Param("asOfDate") asOfDate: LocalDate): List<AccountBalanceProjection>

    fun existsByCategoryId(categoryId: Long): Boolean

    fun findBySeriesIdAndSeriesIndexGreaterThanOrderBySeriesIndexAsc(
        seriesId: String,
        seriesIndex: Int
    ): List<Statement>
}

interface MonthlyStatementTotalsProjection {
    val monthlyIncome: BigDecimal
    val monthlyExpenses: BigDecimal
}

interface AccountBalanceProjection {
    val accountDescription: String
    val balance: BigDecimal
}
