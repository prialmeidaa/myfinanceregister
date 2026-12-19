package paa.myfinanceregister.ui.views

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Account

class StatementFilterSidebarTests {
    @Test
    fun accountFilterOffersOnlyActiveAccounts() {
        val active = Account(1, "Checking")
        val inactive = Account(2, "Closed", active = false)
        val sidebar = StatementFilterSidebar(emptyList(), listOf(active, inactive)) {}

        assertThat(sidebar.accountFilter.availableAccounts).containsExactly(active)

        sidebar.accountFilter.checkboxFor(1).value = true

        assertThat(sidebar.selectedAccountIds()).containsExactly(1)
    }
}
