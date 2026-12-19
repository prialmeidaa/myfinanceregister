package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.checkbox.CheckboxGroup
import com.vaadin.flow.component.html.H3
import com.vaadin.flow.component.html.H4
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category

internal class StatementFilterSidebar(
    categories: List<Category>,
    accounts: List<Account>,
    onSelectionChanged: () -> Unit
) : VerticalLayout() {
    internal val categoryFilter = CategoryTreeFilter(categories, onSelectionChanged)
    internal val availableAccounts = accounts.filter { it.active }
    internal val accountFilter = CheckboxGroup<Account>("Accounts").apply {
        setItems(availableAccounts)
        setItemLabelGenerator { it.description }
        addValueChangeListener { onSelectionChanged() }
    }

    init {
        addClassName("statement-filter-sidebar")
        setPadding(false)
        setSpacing(false)
        add(
            H3("Filters"),
            H4("Categories"),
            categoryFilter,
            accountFilter
        )
    }

    fun selectedCategoryIds(): Set<Long> = categoryFilter.selectedCategoryIds()

    fun selectedAccountIds(): Set<Long> = accountFilter.value.mapNotNull { it.id }.toSet()
}
