package paa.myfinanceregister.ui.components

import com.vaadin.flow.component.combobox.MultiSelectComboBox
import com.vaadin.flow.component.combobox.MultiSelectComboBox.AutoExpandMode
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.data.renderer.ComponentRenderer
import paa.myfinanceregister.domain.model.Statement
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class StatementPeriodFilter(
    private val onSelectionChange: () -> Unit
) : HorizontalLayout() {
    internal val yearFilter = MultiSelectComboBox<Int>("Year").apply {
        placeholder = "All years"
        setItemLabelGenerator { it.toString() }
        setClearButtonVisible(true)
        setWidth(FILTER_WIDTH)
        setMaxWidth(FILTER_MAX_WIDTH)
        setAutoExpand(AutoExpandMode.BOTH)
    }
    internal val monthRenderer = ComponentRenderer<Span, Int> { month ->
        Span(monthLabel(month))
    }
    internal val monthFilter = MultiSelectComboBox<Int>("Month").apply {
        placeholder = "All months"
        setItems(MONTHS)
        setItemLabelGenerator { month -> monthLabel(month) }
        setRenderer(monthRenderer)
        setClearButtonVisible(true)
        setWidth(FILTER_WIDTH)
        setMaxWidth(FILTER_MAX_WIDTH)
        setAutoExpand(AutoExpandMode.BOTH)
    }
    private var updatingOptions = false

    init {
        add(yearFilter, monthFilter)
        val currentMonth = YearMonth.now()
        yearFilter.setItems(currentMonth.year)
        yearFilter.value = setOf(currentMonth.year)
        monthFilter.value = setOf(currentMonth.monthValue)
        yearFilter.addValueChangeListener { if (!updatingOptions) onSelectionChange() }
        monthFilter.addValueChangeListener { if (!updatingOptions) onSelectionChange() }
    }

    fun updateOptions(statements: List<Statement>) {
        val selectedYears = yearFilter.value
        val selectedMonths = monthFilter.value
        val years = (statements.map { it.date.year } + YearMonth.now().year)
            .distinct()
            .sortedDescending()
        updatingOptions = true
        try {
            yearFilter.setItems(years)
            yearFilter.value = selectedYears.intersect(years.toSet())
            monthFilter.setItems(MONTHS)
            monthFilter.value = selectedMonths.intersect(MONTHS.toSet())
        } finally {
            updatingOptions = false
        }
    }

    fun filter(statements: List<Statement>): List<Statement> {
        val selectedYears = yearFilter.value
        val selectedMonths = monthFilter.value
        return statements.filter { statement ->
            (selectedYears.isEmpty() || statement.date.year in selectedYears) &&
                (selectedMonths.isEmpty() || statement.date.monthValue in selectedMonths)
        }
    }

    private fun monthLabel(month: Int): String =
        Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    private companion object {
        const val FILTER_WIDTH = "22rem"
        const val FILTER_MAX_WIDTH = "100%"
        val MONTHS = (1..12).toList()
    }
}
