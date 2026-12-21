package paa.myfinanceregister.ui.components

import com.vaadin.flow.component.combobox.MultiSelectComboBox.AutoExpandMode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import paa.myfinanceregister.domain.model.Statement
import java.time.LocalDate
import java.time.YearMonth

class StatementPeriodFilterTests {
    @Test
    fun defaultsToTheCurrentYearAndMonthEvenWhenThereAreNoStatementsInThatMonth() {
        val statements = listOf(statement(YearMonth.now().minusMonths(1).atDay(5)))
        val filter = StatementPeriodFilter {}
        filter.updateOptions(statements)

        assertThat(filter.yearFilter.value).containsExactly(YearMonth.now().year)
        assertThat(filter.monthFilter.value).containsExactly(YearMonth.now().monthValue)
        assertThat(filter.filter(statements)).isEmpty()
    }

    @Test
    fun filtersBySelectedYearsAndMonths() {
        val statements = listOf(
            statement(LocalDate.of(2026, 10, 5)),
            statement(LocalDate.of(2025, 10, 5)),
            statement(LocalDate.of(2026, 8, 5))
        )
        val filter = StatementPeriodFilter {}
        filter.updateOptions(statements)
        filter.yearFilter.value = setOf(2026)
        filter.monthFilter.value = setOf(10, 8)

        assertThat(filter.filter(statements)).containsExactly(statements[0], statements[2])
    }

    @Test
    fun clearingMonthSelectionLeavesAllMonthsInSelectedYearsVisible() {
        val statements = listOf(
            statement(LocalDate.of(2026, 10, 5)),
            statement(LocalDate.of(2026, 9, 5)),
            statement(LocalDate.of(2025, 10, 5))
        )
        val filter = StatementPeriodFilter {}
        filter.yearFilter.value = setOf(2026)
        filter.monthFilter.value = emptySet()

        assertThat(filter.filter(statements)).containsExactly(statements[0], statements[1])
    }

    @Test
    fun selectedValuesUseReadableLabelsAndRemainVisibleAsChips() {
        val filter = StatementPeriodFilter {}
        filter.monthFilter.value = setOf(1, 2)
        filter.yearFilter.value = setOf(2026)

        assertThat(filter.monthRenderer.createComponent(1).text).isEqualTo("January")
        assertThat(filter.monthRenderer.createComponent(2).text).isEqualTo("February")
        assertThat(filter.monthFilter.itemLabelGenerator.apply(1)).isEqualTo("January")
        assertThat(filter.monthFilter.itemLabelGenerator.apply(2)).isEqualTo("February")
        assertThat(filter.yearFilter.itemLabelGenerator.apply(2026)).isEqualTo("2026")
        assertThat(filter.monthFilter.autoExpand).isEqualTo(AutoExpandMode.BOTH)
        assertThat(filter.yearFilter.autoExpand).isEqualTo(AutoExpandMode.BOTH)
        assertThat(filter.monthFilter.width).isEqualTo("22rem")
        assertThat(filter.yearFilter.width).isEqualTo("22rem")
        assertThat(filter.monthFilter.value).containsExactlyInAnyOrder(1, 2)
        assertThat(filter.yearFilter.value).containsExactly(2026)
    }

    private fun statement(date: LocalDate) = Statement(
        date = date,
        description = "Purchase",
        category = Category(1, "Food"),
        account = Account(1, "Checking")
    )
}
