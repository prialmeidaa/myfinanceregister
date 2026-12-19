package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.shared.Tooltip
import paa.myfinanceregister.domain.model.Account
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

internal class AccountBalanceFilter(
    accounts: List<Account>,
    private val onSelectionChanged: () -> Unit
) : VerticalLayout() {
    internal val availableAccounts = accounts.filter { it.active }
    private val checkboxes = mutableMapOf<Long, Checkbox>()
    private val balanceLabels = mutableMapOf<Long, Span>()

    init {
        addClassName("statement-account-filter")
        setPadding(false)
        setSpacing(false)
        availableAccounts.forEach { add(createAccountCheckbox(it)) }
    }

    fun selectedAccountIds(): Set<Long> =
        checkboxes.filterValues { it.value }.keys.toSet()

    fun updateBalances(balances: Map<Long, BigDecimal>) {
        availableAccounts.forEach { account ->
            val accountId = requireNotNull(account.id)
            balanceLabels.getValue(accountId).text = formatBalance(balances[accountId] ?: BigDecimal.ZERO)
        }
    }

    internal fun checkboxFor(accountId: Long): Checkbox = checkboxes.getValue(accountId)

    internal fun balanceLabelFor(accountId: Long): Span = balanceLabels.getValue(accountId)

    private fun createAccountCheckbox(account: Account): Checkbox {
        val accountId = requireNotNull(account.id)
        val balanceLabel = Span(formatBalance(BigDecimal.ZERO)).apply {
            addClassName("statement-account-balance")
            Tooltip.forComponent(this).withText(BALANCE_TOOLTIP)
        }
        balanceLabels[accountId] = balanceLabel
        val label = HorizontalLayout(Span(account.description), balanceLabel).apply {
            addClassName("statement-account-checkbox-label")
            setWidthFull()
            setAlignItems(FlexComponent.Alignment.CENTER)
            setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN)
        }
        return Checkbox().apply {
            setLabelComponent(label)
            setAriaLabel(account.description)
            setWidthFull()
            addValueChangeListener { onSelectionChanged() }
            checkboxes[accountId] = this
        }
    }

    private fun formatBalance(balance: BigDecimal): String =
        NumberFormat.getCurrencyInstance(BRAZILIAN_LOCALE).format(balance)

    private companion object {
        const val BALANCE_TOOLTIP = "Balance through today's date, including previous balance."
        val BRAZILIAN_LOCALE = Locale.forLanguageTag("pt-BR")
    }
}
