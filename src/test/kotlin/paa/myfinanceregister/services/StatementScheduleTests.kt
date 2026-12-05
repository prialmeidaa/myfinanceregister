package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementTransactionType
import java.math.BigDecimal
import java.time.LocalDate
import java.time.Year

class StatementScheduleTests {
    @Test
    fun createsInstallmentsMonthlyStartingAtTheEnteredInstallment() {
        val baseDate = LocalDate.of(2026, 10, 28)
        val schedule = StatementSchedule.create(
            installmentData(2, 3), baseDate, Year.of(2026)
        )

        assertThat(schedule.map { it.date }).containsExactly(
            baseDate, baseDate.plusMonths(1)
        )
        assertThat(schedule.map { it.index }).containsExactly(2, 3)
    }

    @Test
    fun rejectsAnInstallmentNumberGreaterThanTheTotal() {
        assertThatThrownBy {
            StatementSchedule.create(installmentData(4, 3), LocalDate.now(), Year.of(2026))
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun replacesAnExistingInstallmentSuffixWithTheCurrentNumber() {
        assertThat(
            StatementSchedule.installmentDescription(
                "Purchase (1 de 2) (Total: 50,00)", 2, 2, BigDecimal("25.00")
            )
        ).isEqualTo("Purchase (2 de 2) (Total: 50,00)")
    }

    @Test
    fun rejectsInstallmentDescriptionThatExceedsTheDatabaseLimit() {
        assertThatThrownBy {
            StatementSchedule.installmentDescription(
                "P".repeat(Statement.MAX_DESCRIPTION_LENGTH), 1, 2, BigDecimal.ONE
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("Description is too long for installment numbering")
    }

    @Test
    fun formatsInstallmentTotalForDisplay() {
        assertThat(StatementSchedule.installmentTotal(BigDecimal("25.50"), 3)).isEqualTo("76,50")
    }

    private fun installmentData(number: Int, count: Int) = StatementFormData(
        LocalDate.of(2026, 10, 28), "Purchase", 1, 2, null,
        StatementTransactionType.INSTALLMENT, number, count
    )
}
