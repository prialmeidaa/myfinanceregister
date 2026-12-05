package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.card.Card
import com.vaadin.flow.component.card.CardVariant
import com.vaadin.flow.component.dependency.CssImport
import com.vaadin.flow.component.grid.ColumnTextAlign
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.grid.GridVariant
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.PageTitle
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll
import paa.myfinanceregister.services.AccountBalanceSummary
import paa.myfinanceregister.services.HomeSummary
import paa.myfinanceregister.services.HomeSummaryService
import paa.myfinanceregister.ui.components.ViewTitle
import paa.myfinanceregister.ui.layout.MainLayout
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Route(value = "", layout = MainLayout::class)
@PageTitle("Home")
@PermitAll
@CssImport("./styles/view-title.css")
@CssImport("./styles/home-view.css")
class MainView(private val summaryService: HomeSummaryService) : VerticalLayout() {
    init {
        val summary = summaryService.getSummary()
        add(
            ViewTitle("Home"),
            createMonthlySummary(summary),
            H2("Account balances through ${LocalDate.now().format(DATE_FORMATTER)}")
                .apply { addClassName("home-section-title") },
            createAccountBalanceGrid(summary.accountBalances)
        )
        addClassName("home-view")
    }

    private fun createMonthlySummary(summary: HomeSummary): Card =
        Card().apply {
            setTitle(Span("Monthly income and expenses"))
            addThemeVariants(CardVariant.OUTLINED)
            addClassName("home-month-summary")
            add(
                HorizontalLayout(
                    createMonthlyTotal("Income", summary.monthlyIncome, "home-month-income"),
                    createMonthlyTotal("Expenses", summary.monthlyExpenses, "home-month-expenses")
                ).apply {
                    setWidthFull()
                    setWrap(true)
                    addClassName("home-month-values")
                }
            )
        }

    private fun createMonthlyTotal(label: String, amount: BigDecimal, style: String): VerticalLayout =
        VerticalLayout(Span(label), Span(formatCurrency(amount))).apply {
            setPadding(false)
            setSpacing(false)
            addClassNames("home-summary-item", style)
            children.toList().last().addClassName("home-summary-amount")
            children.toList().first().addClassName("home-summary-label")
        }

    private fun createAccountBalanceGrid(balances: List<AccountBalanceSummary>): Grid<AccountBalanceSummary> =
        Grid<AccountBalanceSummary>().apply {
            setItems(balances)
            addColumn(AccountBalanceSummary::accountDescription).setHeader("Account")
            addColumn { formatCurrency(it.balance) }
                .setHeader("Balance")
                .setTextAlign(ColumnTextAlign.END)
                .setPartNameGenerator(::balanceCellPart)
            addThemeVariants(GridVariant.NO_BORDER, GridVariant.ROW_STRIPES)
            addClassName("home-balance-grid")
        }

    private fun balanceCellPart(balance: AccountBalanceSummary): String =
        when (balance.balance.signum()) {
            -1 -> NEGATIVE_BALANCE_PART
            1 -> POSITIVE_BALANCE_PART
            else -> NEUTRAL_BALANCE_PART
        }

    private fun formatCurrency(amount: BigDecimal): String =
        NumberFormat.getCurrencyInstance(BRAZILIAN_LOCALE).format(amount)

    private companion object {
        const val POSITIVE_BALANCE_PART = "home-balance-positive"
        const val NEGATIVE_BALANCE_PART = "home-balance-negative"
        const val NEUTRAL_BALANCE_PART = "home-balance-neutral"
        val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val BRAZILIAN_LOCALE = Locale.forLanguageTag("pt-BR")
    }
}
