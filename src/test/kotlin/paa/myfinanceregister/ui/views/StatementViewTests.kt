package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.dependency.CssImport
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.combobox.ComboBox
import com.vaadin.flow.component.combobox.MultiSelectComboBox
import com.vaadin.flow.component.Component
import com.vaadin.flow.component.html.H4
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.data.provider.Query
import com.vaadin.flow.data.renderer.ComponentRenderer
import com.vaadin.flow.router.PageTitle
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.AccountRepository
import paa.myfinanceregister.domain.repository.StatementRepository
import paa.myfinanceregister.services.AccountService
import paa.myfinanceregister.services.CategoryService
import paa.myfinanceregister.services.HomeSummaryService
import paa.myfinanceregister.services.StatementService
import paa.myfinanceregister.ui.components.StatementPeriodFilter
import paa.myfinanceregister.ui.components.ViewTitle
import paa.myfinanceregister.ui.layout.MainLayout
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class StatementViewTests {
    @Test
    fun newStatementButtonAndFiltersOccupySeparateRows() {
        val view = createView(Mockito.mock(StatementService::class.java))
        val rows = view.children.toList().filterIsInstance<HorizontalLayout>()
        val actions = rows[0]
        val actionComponents = actions.children.toList()
        val contentComponents = rows[1].children.toList()
        val sidebar = contentComponents.filterIsInstance<StatementFilterSidebar>().single()
        val mainContent = contentComponents.filterIsInstance<VerticalLayout>()
            .single { layout -> layout.children.toList().any { it is Grid<*> } }
        val periodControls = mainContent.children.toList().filterIsInstance<HorizontalLayout>().single()

        assertThat(actions.width).isEqualTo("100%")
        assertThat(actionComponents.first()).isInstanceOf(ViewTitle::class.java)
        assertThat((actionComponents.first() as ViewTitle).text).isEqualTo("Statement")
        assertThat(actionComponents.last()).isInstanceOf(Button::class.java)
        assertThat((actionComponents.last() as Button).text).isEqualTo("New statement")
        assertThat(actions.getFlexGrow(actionComponents.first())).isEqualTo(1.0)
        assertThat(sidebar.hasClassName("statement-filter-sidebar")).isTrue()
        assertThat(sidebar.categoryFilter.hasClassName("statement-category-tree")).isTrue()
        val periodFilters = periodControls.children.toList()
            .filterIsInstance<StatementPeriodFilter>().single()
            .children.toList().filterIsInstance<MultiSelectComboBox<*>>().map { it.label }
        assertThat(periodFilters).containsExactly("Year", "Month")
        assertThat(sidebar.children.toList().filterIsInstance<H4>().map { it.text })
            .containsExactly("Accounts", "Categories")
        val previousBalance = periodControls.children.toList()
            .filterIsInstance<Checkbox>().single()
        assertThat(previousBalance.label)
            .isEqualTo("Include previous balance")
        assertThat(previousBalance.value).isTrue()
    }

    @Test
    fun statementViewUsesSharedLayoutAndShowsCurrentMonthInitially() {
        val currentMonth = YearMonth.now()
        val statements = listOf(
            statement(currentMonth.atDay(5), "Current month"),
            statement(currentMonth.minusMonths(1).atDay(5), "Previous month")
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val view = createView(service)
        val route = StatementView::class.java.getAnnotation(Route::class.java)
        val title = StatementView::class.java.getAnnotation(PageTitle::class.java)
        val cssImports = StatementView::class.java.getAnnotationsByType(CssImport::class.java)
        val grid = grid(view)

        assertThat(route.value).isEqualTo("statement")
        assertThat(route.layout.java).isEqualTo(MainLayout::class.java)
        assertThat(title.value).isEqualTo("Statement")
        assertThat(cssImports.map { it.value })
            .containsExactly("./styles/statement-view.css", "./styles/view-title.css")
        assertThat(StatementView::class.java.isAnnotationPresent(PermitAll::class.java)).isTrue()
        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactly(statements.first())
    }

    @Test
    fun categoryFilterDefaultsToAllCategoriesAndFiltersStatements() {
        val currentMonth = YearMonth.now()
        val food = Category(1, "Food")
        val groceries = Category(2, "Groceries", food)
        val freshFood = Category(3, "Fresh food", groceries)
        val income = Category(4, "Income")
        val transport = Category(5, "Transport")
        val statements = listOf(
            statement(currentMonth.atDay(5), "Food", category = food),
            statement(currentMonth.atDay(6), "Groceries", category = groceries),
            statement(currentMonth.atDay(7), "Fresh food", category = freshFood),
            statement(currentMonth.atDay(8), "Salary", category = income),
            statement(currentMonth.atDay(9), "Bus", category = transport)
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val view = createView(service, categories = listOf(food, groceries, freshFood, income, transport))
        val filter = filterSidebar(view).categoryFilter

        assertThat(filter.selectedCategoryIds()).isEmpty()
        val grid = grid(view)
        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactlyElementsOf(statements)

        filter.checkboxFor(requireNotNull(food.id)).value = true

        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactly(statements[0], statements[1], statements[2])

        filter.checkboxFor(requireNotNull(freshFood.id)).value = false

        assertThat(filter.selectedCategoryIds())
            .containsExactlyInAnyOrder(food.id, groceries.id)
        assertThat(filter.checkboxFor(requireNotNull(food.id)).isIndeterminate).isTrue()
        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactly(statements[0], statements[1])
    }

    @Test
    fun accountFilterDefaultsToAllAccountsAndIncludesMultipleAccountsAndTransfersToThem() {
        val currentMonth = YearMonth.now()
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val otherAccount = Account(3, "Other")
        val transfer = statement(currentMonth.atDay(5), "Savings transfer", account = checking).apply {
            kind = StatementKind.TRANSFER
            destinationAccount = savings
        }
        val other = statement(currentMonth.atDay(8), "Other account", account = otherAccount)
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(listOf(transfer, other))
        val view = createView(service, accounts = listOf(checking, savings, otherAccount))
        val filter = filterSidebar(view).accountFilter

        assertThat(filter.selectedAccountIds()).isEmpty()
        val grid = grid(view)
        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactlyElementsOf(listOf(transfer, other))

        filter.checkboxFor(requireNotNull(savings.id)).value = true
        filter.checkboxFor(requireNotNull(otherAccount.id)).value = true

        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactly(transfer, other)
    }

    @Test
    fun newStatementPrefillsAccountWhenExactlyOneAccountIsFiltered() {
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val view = createView(Mockito.mock(StatementService::class.java), accounts = listOf(checking, savings))
        filterSidebar(view).accountFilter.checkboxFor(requireNotNull(savings.id)).value = true

        val dialog = view.createFormDialog()
        val accountField = dialog.walkChildren().filterIsInstance<ComboBox<Account>>()
            .single { it.label == "Account" }

        assertThat(accountField.value).isSameAs(savings)
    }

    @Test
    fun newStatementDoesNotPrefillAccountWhenMultipleAccountsAreFiltered() {
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val view = createView(Mockito.mock(StatementService::class.java), accounts = listOf(checking, savings))
        val accountFilter = filterSidebar(view).accountFilter
        accountFilter.checkboxFor(requireNotNull(checking.id)).value = true
        accountFilter.checkboxFor(requireNotNull(savings.id)).value = true

        val dialog = view.createFormDialog()
        val accountField = dialog.walkChildren().filterIsInstance<ComboBox<Account>>()
            .single { it.label == "Account" }

        assertThat(accountField.value).isNull()
    }

    @Test
    fun accountFilterShowsBalanceThroughTodayIncludingPreviousStatements() {
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val today = LocalDate.now()
        val transfer = statement(today, "Transfer", "40.00", account = checking).apply {
            kind = StatementKind.TRANSFER
            destinationAccount = savings
        }
        val statements = listOf(
            statement(today.minusDays(2), "Income", "100.00", account = checking)
                .apply { kind = StatementKind.INCOME },
            statement(today.minusDays(1), "Expense", "-25.00", account = checking)
                .apply { kind = StatementKind.EXPENSE },
            transfer,
            statement(today.plusDays(1), "Future", "500.00", account = checking)
                .apply { kind = StatementKind.INCOME }
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val accountFilter = filterSidebar(createView(service, accounts = listOf(checking, savings)))
            .accountFilter

        assertThat(accountFilter.balanceLabelFor(1).text).isEqualTo(formatCurrency(BigDecimal("35.00")))
        assertThat(accountFilter.balanceLabelFor(2).text).isEqualTo(formatCurrency(BigDecimal("40.00")))
    }

    @Test
    fun dailyBalanceUsesOnlyTheSelectedAccountSideOfATransfer() {
        val checking = Account(1, "Checking")
        val savings = Account(2, "Savings")
        val transfer = statement(YearMonth.now().atDay(5), "Savings transfer", "50.00", account = checking).apply {
            kind = StatementKind.TRANSFER
            destinationAccount = savings
        }
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(listOf(transfer))
        val view = createView(service, accounts = listOf(checking, savings))
        val accountFilter = filterSidebar(view).accountFilter

        accountFilter.checkboxFor(requireNotNull(savings.id)).value = true

        val rows = grid(view).dataProvider.fetch(Query()).toList()
        assertThat(rows.filter { it.totalType == null }.map { it.account }).containsExactly("Savings")
        assertThat(rows.single { it.totalType == StatementTotalType.DAILY }.amount)
            .isEqualByComparingTo("50.00")
    }

    @Test
    fun selectingMultipleYearsAndMonthsFiltersStatementsToThosePeriods() {
        val statements = listOf(
            statement(LocalDate.of(2026, 10, 5), "October", "30.00"),
            statement(LocalDate.of(2026, 9, 5), "September", "200.00"),
            statement(LocalDate.of(2026, 8, 5), "August", "-5.00")
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val view = createView(service)
        val periodFilter = view.walkChildren().filterIsInstance<StatementPeriodFilter>().single()
        periodFilter.yearFilter.value = setOf(2026)
        periodFilter.monthFilter.value = setOf(10, 8)
        val grid = grid(view)

        assertThat(grid.dataProvider.fetch(Query()).toList().mapNotNull { it.statement })
            .containsExactly(statements[2], statements[0])
        assertThat(grid.dataProvider.fetch(Query()).toList()
            .filter { it.totalType == StatementTotalType.DAILY }
            .map { it.amount })
            .containsExactly(BigDecimal("-5.00"), BigDecimal("225.00"))
    }

    @Test
    fun previousBalanceIncludesEarlierMonthsDespiteCategoryFilterAndCanBeDisabled() {
        val currentMonth = YearMonth.now()
        val checking = Account(1, "Checking")
        val otherAccount = Account(2, "Other")
        val otherCategory = Category(1, "Other category")
        val salaryCategory = Category(2, "Salary")
        val statements = listOf(
            statement(
                currentMonth.minusMonths(1).atDay(20),
                "Earlier purchase",
                "100.00",
                category = otherCategory,
                account = checking
            ),
            statement(
                currentMonth.minusMonths(1).atDay(21),
                "Other account purchase",
                "900.00",
                category = otherCategory,
                account = otherAccount
            ),
            statement(
                currentMonth.atDay(5),
                "Salary",
                "50.00",
                category = salaryCategory,
                account = checking
            )
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val view = createView(service, categories = listOf(otherCategory, salaryCategory), accounts = listOf(checking, otherAccount))
        val filterSidebar = filterSidebar(view)
        filterSidebar.categoryFilter.checkboxFor(requireNotNull(salaryCategory.id)).value = true
        filterSidebar.accountFilter.checkboxFor(requireNotNull(checking.id)).value = true
        val previousBalance = view.walkChildren().filterIsInstance<Checkbox>()
            .single { it.label == "Include previous balance" }
        val grid = grid(view)
        val dailyBalance = {
            grid.dataProvider.fetch(Query()).toList()
                .single { it.totalType == StatementTotalType.DAILY }.amount
        }
        assertThat(dailyBalance()).isEqualByComparingTo("150.00")

        previousBalance.value = false

        assertThat(dailyBalance()).isEqualByComparingTo("50.00")
    }

    @Test
    fun showsDailyBalancesIncludingNegativeStatements() {
        val currentMonth = YearMonth.now()
        val statements = listOf(
            statement(currentMonth.atDay(5), "Purchase", "100.00"),
            statement(currentMonth.atDay(5), "Refund", "-25.00"),
            statement(currentMonth.atDay(8), "Another purchase", "10.00")
        )
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(statements)
        val grid = grid(createView(service))
        val rows = grid.dataProvider.fetch(Query()).toList()

        val totalRows = rows.filter { it.totalType != null }
        assertThat(totalRows).hasSize(2)
        assertThat(totalRows).allSatisfy {
            assertThat(it.date).isEmpty()
            assertThat(it.description).isEmpty()
            assertThat(it.category).isEmpty()
            assertThat(it.account).isEqualTo("Daily balance")
        }
        val dailyTotals = totalRows.filter { it.totalType == StatementTotalType.DAILY }
        assertThat(dailyTotals.map { it.amount })
            .containsExactly(BigDecimal("75.00"), BigDecimal("85.00"))
    }

    @Test
    fun transferCreatesNegativeOriginAndPositiveDestinationRowsWithNeutralDailyBalance() {
        val transfer = statement(LocalDate.of(2026, 10, 5), "Savings", "50.00").apply {
            kind = StatementKind.TRANSFER
            destinationAccount = Account(2, "Savings")
        }

        val rows = StatementGridRowFactory.create(listOf(transfer))
        val transactionRows = rows.filter { it.totalType == null }
        val dailyBalance = rows.single { it.totalType == StatementTotalType.DAILY }

        assertThat(transactionRows.map { it.category }).containsExactly("Transfer", "Transfer")
        assertThat(transactionRows.map { it.account }).containsExactly("Checking", "Savings")
        assertThat(transactionRows.map { it.amount })
            .containsExactly(BigDecimal("-50.00"), BigDecimal("50.00"))
        assertThat(transactionRows.map { it.statement }).containsExactly(transfer, null)
        assertThat(dailyBalance.amount).isEqualByComparingTo("0.00")
    }

    @Test
    fun editActionOpensAndClosesInlineDetailsForAStatementRow() {
        val statement = statement(YearMonth.now().atDay(5), "Purchase")
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(listOf(statement))
        val grid = grid(createView(service))
        val row = grid.dataProvider.fetch(Query()).toList().first { it.statement != null }
        val renderer = grid.columns.first().renderer as ComponentRenderer<HorizontalLayout, StatementGridRow>
        val editButton = renderer.createComponent(row).children.toList().filterIsInstance<Button>().first()

        editButton.click()
        assertThat(grid.isDetailsVisible(row)).isTrue()

        editButton.click()
        assertThat(grid.isDetailsVisible(row)).isFalse()
    }

    @Test
    fun consolidationCheckboxSavesImmediatelyAndRefreshesTheGrid() {
        val statement = statement(YearMonth.now().atDay(5), "Purchase").apply { id = 1 }
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(listOf(statement))
        Mockito.`when`(service.consolidate(1)).thenAnswer {
            statement.consolidated = true
            statement
        }
        val grid = grid(createView(service))
        val row = grid.dataProvider.fetch(Query()).toList().first { it.totalType == null }
        val renderer = grid.columns.first().renderer as ComponentRenderer<HorizontalLayout, StatementGridRow>
        val checkbox = renderer.createComponent(row).children.toList()
            .filterIsInstance<Checkbox>().single()

        Mockito.mockStatic(Notification::class.java).use {
            checkbox.value = true

            Mockito.verify(service).consolidate(1)
            assertThat(grid.dataProvider.fetch(Query()).toList().first { it.totalType == null }.consolidated)
                .isTrue()
        }
    }

    @Test
    fun gridFormatsDatesAndAmountsForBrazilianLocale() {
        val statement = statement(LocalDate.of(2026, 10, 5), "Purchase", "1234.50")
        val rows = StatementGridRowFactory.create(listOf(statement))

        assertThat(rows.first().date).isEqualTo("05/10/2026")
        assertThat(rows[1].date).isEmpty()
        assertThat(rows[1].description).isEmpty()
        assertThat(rows[1].account).isEqualTo("Daily balance")
        assertThat(StatementGridRowFactory.formatAmount(rows.first().amount)).isEqualTo("+1.234,50")
    }

    @Test
    fun assignsGridCellPartsForTotalsAndAmountSigns() {
        val row = StatementGridRow(
            "", "", "", "", BigDecimal("10.00"), totalType = StatementTotalType.DAILY
        )

        assertThat(StatementGridStyling.amountCellParts(row))
            .isEqualTo("statement-total statement-amount-positive")
        assertThat(StatementGridStyling.amountCellParts(row.copy(amount = BigDecimal("-5.00"))))
            .isEqualTo("statement-total statement-amount-negative")
        assertThat(StatementGridStyling.accountCellParts(row))
            .isEqualTo("statement-total statement-total-label")
    }

    @Test
    fun deleteStatementRemovesItAndRefreshesTheGrid() {
        val statement = statement(YearMonth.now().atDay(5), "Lunch").apply { id = 1 }
        val service = Mockito.mock(StatementService::class.java)
        Mockito.`when`(service.findAll()).thenReturn(listOf(statement), emptyList())
        val view = createView(service)
        val grid = grid(view)

        Mockito.mockStatic(Notification::class.java).use { notifications ->
            view.deleteStatement(statement)

            Mockito.verify(service).delete(1)
            assertThat(grid.dataProvider.fetch(Query()).toList()).isEmpty()
            notifications.verify {
                Notification.show(
                    "Statement deleted",
                    5000,
                    Notification.Position.TOP_CENTER
                )
            }
        }
    }

    private fun createView(
        service: StatementService,
        categories: List<Category> = emptyList(),
        accounts: List<Account> = listOf(Account(1, "Checking"))
    ): StatementView {
        val categoryService = Mockito.mock(CategoryService::class.java)
        val accountService = Mockito.mock(AccountService::class.java)
        Mockito.`when`(categoryService.findAll()).thenReturn(categories)
        Mockito.`when`(accountService.findAll()).thenReturn(accounts)
        val statementRepository = Mockito.mock(StatementRepository::class.java)
        val accountRepository = Mockito.mock(AccountRepository::class.java)
        val homeSummaryService = HomeSummaryService(statementRepository, accountRepository)
        return StatementView(service, categoryService, accountService, homeSummaryService)
    }

    private fun formatCurrency(amount: BigDecimal): String =
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(amount)

    private fun filterSidebar(view: StatementView): StatementFilterSidebar =
        view.walkChildren().filterIsInstance<StatementFilterSidebar>().single()

    private fun grid(view: StatementView): Grid<StatementGridRow> =
        view.walkChildren().filterIsInstance<Grid<StatementGridRow>>().single()

    private fun Component.walkChildren(): List<Component> =
        listOf(this) + children.toList().flatMap { it.walkChildren() }

    private fun statement(
        date: LocalDate,
        description: String,
        amount: String = "0.00",
        category: Category = Category(1, "Food"),
        account: Account = Account(1, "Checking")
    ) = Statement(
        date = date,
        description = description,
        category = category,
        account = account,
        amount = BigDecimal(amount)
    )
}
