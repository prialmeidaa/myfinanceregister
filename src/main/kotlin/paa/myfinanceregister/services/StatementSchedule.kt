package paa.myfinanceregister.services

import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementTransactionType
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

internal data class ScheduledStatement(val date: LocalDate, val index: Int, val count: Int)

internal object StatementSchedule {
    private val installmentSuffix = Regex(""" \(\d+ de \d+\)(?: \(Total: [^)]+\))?$""")
    private val brazilianLocale = Locale.forLanguageTag("pt-BR")

    fun create(data: StatementFormData, date: LocalDate, currentYear: Year): List<ScheduledStatement> =
        when (data.transactionType) {
            StatementTransactionType.SINGLE -> listOf(ScheduledStatement(date, 1, 1))
            StatementTransactionType.RECURRING -> recurringDates(date, currentYear)
            StatementTransactionType.INSTALLMENT -> installmentDates(
                date,
                requireNotNull(data.installmentNumber) { "Installment number is required" },
                requireNotNull(data.installmentCount) { "Installment count is required" }
            )
        }

    private fun recurringDates(date: LocalDate, year: Year): List<ScheduledStatement> {
        val lastMonth = YearMonth.of(year.value, 12)
        if (YearMonth.from(date) > lastMonth) return listOf(ScheduledStatement(date, 1, 1))
        val count = ChronoUnit.MONTHS.between(YearMonth.from(date), lastMonth).toInt() + 1
        return (0 until count).map { offset ->
            ScheduledStatement(date.plusMonths(offset.toLong()), offset + 1, count)
        }
    }

    fun description(
        description: String,
        transactionType: StatementTransactionType,
        occurrence: ScheduledStatement,
        amount: BigDecimal
    ): String = if (transactionType == StatementTransactionType.INSTALLMENT) {
        installmentDescription(description, occurrence.index, occurrence.count, amount)
    } else {
        baseDescription(description)
    }

    fun installmentDescription(description: String, number: Int, count: Int, amount: BigDecimal): String {
        val baseDescription = baseDescription(description)
        val suffix = " ($number de $count) (Total: ${formatTotal(amount, count)})"
        require(baseDescription.length + suffix.length <= Statement.MAX_DESCRIPTION_LENGTH) {
            "Description is too long for installment numbering"
        }
        return baseDescription + suffix
    }

    fun installmentTotal(amount: BigDecimal?, count: Int?): String? {
        if (amount == null || count == null || count <= 0) return null
        return formatTotal(amount, count)
    }

    fun baseDescription(description: String): String = description.replace(installmentSuffix, "")

    private fun formatTotal(amount: BigDecimal, count: Int): String =
        NumberFormat.getNumberInstance(brazilianLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(amount.abs().multiply(BigDecimal.valueOf(count.toLong())))

    private fun installmentDates(
        date: LocalDate,
        installmentNumber: Int,
        installmentCount: Int
    ): List<ScheduledStatement> {
        require(installmentNumber > 0) { "Installment number must be positive" }
        require(installmentCount >= installmentNumber) { "Installment count must be at least the installment number" }
        return (installmentNumber..installmentCount).map { number ->
            ScheduledStatement(date.plusMonths((number - installmentNumber).toLong()), number, installmentCount)
        }
    }
}
