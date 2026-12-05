package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.card.Card
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.services.AccountBalanceSummary
import paa.myfinanceregister.services.HomeSummary
import paa.myfinanceregister.services.HomeSummaryService
import paa.myfinanceregister.ui.layout.MainLayout
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainViewTests {
    @Test
    fun mainViewShowsMonthlyTotalsAndAccountBalances() {
        val service = Mockito.mock(HomeSummaryService::class.java)
        Mockito.`when`(service.getSummary()).thenReturn(
            HomeSummary(
                BigDecimal("125.00"),
                BigDecimal("45.00"),
                listOf(AccountBalanceSummary("Checking", BigDecimal("80.00")))
            )
        )
        val mainView = MainView(service)
        val route = MainView::class.java.getAnnotation(Route::class.java)
        val monthlySummary = mainView.children.toList().filterIsInstance<Card>().single()
        val totals = monthlySummary.children.toList()
            .filterIsInstance<HorizontalLayout>().single()
            .children.toList().filterIsInstance<VerticalLayout>()
        val sectionTitle = mainView.children.toList().filterIsInstance<H2>().single()
        val grid = mainView.children.toList().filterIsInstance<Grid<AccountBalanceSummary>>().single()

        assertThat(route.value).isEmpty()
        assertThat(route.layout.java).isEqualTo(MainLayout::class.java)
        assertThat(MainView::class.java.isAnnotationPresent(PermitAll::class.java)).isTrue()
        assertThat((monthlySummary.title as Span).text)
            .isEqualTo("Monthly income and expenses")
        assertThat(totals.map { it.children.toList().filterIsInstance<Span>().first().text })
            .containsExactly("Income", "Expenses")
        assertThat(totals.map { it.children.toList().filterIsInstance<Span>().last().text })
            .containsExactly("R$ 125,00", "R$ 45,00")
        val currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        assertThat(sectionTitle.text).isEqualTo("Account balances through $currentDate")
        assertThat(grid.columns.map { it.headerText }).containsExactly("Account", "Balance")
        Mockito.verify(service).getSummary()
    }
}
