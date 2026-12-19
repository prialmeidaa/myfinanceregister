package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.html.H3
import com.vaadin.flow.component.html.H4
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import java.math.BigDecimal

internal class StatementFilterSidebar(
    categories: List<Category>,
    accounts: List<Account>,
    onSelectionChanged: () -> Unit
) : VerticalLayout() {
    internal val categoryFilter = CategoryTreeFilter(categories, onSelectionChanged)
    internal val accountFilter = AccountBalanceFilter(accounts, onSelectionChanged)

    init {
        addClassName("statement-filter-sidebar")
        setPadding(false)
        setSpacing(false)
        add(
            H3("Filters"),
            H4("Accounts"),
            accountFilter,
            H4("Categories"),
            categoryFilter
        )
    }

    fun selectedCategoryIds(): Set<Long> = categoryFilter.selectedCategoryIds()

    fun selectedAccountIds(): Set<Long> = accountFilter.selectedAccountIds()

    fun updateAccountBalances(balances: Map<Long, BigDecimal>) {
        accountFilter.updateBalances(balances)
    }
}
