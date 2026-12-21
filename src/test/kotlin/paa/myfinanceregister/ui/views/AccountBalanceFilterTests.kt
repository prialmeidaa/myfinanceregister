package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.shared.Tooltip
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Account
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

class AccountBalanceFilterTests {
    @Test
    fun showsBalancesForActiveAccountsWithDateTooltip() {
        val active = Account(1, "Checking")
        val inactive = Account(2, "Closed", active = false)
        val filter = AccountBalanceFilter(listOf(active, inactive)) {}
        val balanceLabel = filter.balanceLabelFor(1)
        filter.checkboxFor(1).value = true

        filter.updateBalances(mapOf(1L to BigDecimal("1234.56"), 2L to BigDecimal("50.00")))

        assertThat(filter.availableAccounts).containsExactly(active)
        assertThat(filter.selectedAccountIds()).containsExactly(1)
        assertThat(balanceLabel.text).isEqualTo(formatCurrency(BigDecimal("1234.56")))
        assertThat(Tooltip.forComponent(balanceLabel).text)
            .isEqualTo("Balance through today's date, including previous balance.")
    }

    private fun formatCurrency(amount: BigDecimal): String =
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(amount)
}
