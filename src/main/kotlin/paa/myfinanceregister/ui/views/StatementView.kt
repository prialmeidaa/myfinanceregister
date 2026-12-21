package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.dependency.CssImport
import com.vaadin.flow.component.dialog.Dialog
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.PageTitle
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.services.AccountService
import paa.myfinanceregister.services.CategoryService
import paa.myfinanceregister.services.HomeSummaryService
import paa.myfinanceregister.services.StatementFormData
import paa.myfinanceregister.services.StatementService
import paa.myfinanceregister.ui.components.AppNotification
import paa.myfinanceregister.ui.components.StatementFormDialog
import paa.myfinanceregister.ui.components.StatementPeriodFilter
import paa.myfinanceregister.ui.components.ViewTitle
import paa.myfinanceregister.ui.layout.MainLayout
import java.time.LocalDate

@Route(value = "statement", layout = MainLayout::class)
@PageTitle("Statement")
@PermitAll
@CssImport("./styles/statement-view.css")
@CssImport("./styles/view-title.css")
class StatementView(
    private val service: StatementService,
    private val categoryService: CategoryService,
    private val accountService: AccountService,
    private val homeSummaryService: HomeSummaryService
) : VerticalLayout() {
    private val grid = Grid<StatementGridRow>()
    private val periodFilter = StatementPeriodFilter(::refreshGrid)
    private val categories = categoryService.findAll()
    private val accounts = accountService.findAll()
    private val filterSidebar = StatementFilterSidebar(categories, accounts, ::refreshGrid)
    private val includePreviousBalance = Checkbox("Include previous balance").apply {
        value = true
        addValueChangeListener { refreshGrid() }
    }

    init {
        StatementGridStyling.configure(
            grid,
            ::toggleInlineEditor,
            ::confirmDelete,
            ::consolidateStatement
        )
        StatementGridDetails.configure(
            grid,
            StatementGridDetailsConfiguration(
                categories,
                accounts,
                ::saveStatement
            )
        )
        val title = ViewTitle("Statement")
        val actions = HorizontalLayout(
            title,
            Button("New statement") { openForm() }.apply {
                addThemeVariants(ButtonVariant.PRIMARY)
            }
        ).apply {
            setWidthFull()
            setWrap(true)
            setAlignItems(FlexComponent.Alignment.CENTER)
            setFlexGrow(1.0, title)
            addClassName("view-header")
        }
        val periodControls = HorizontalLayout(periodFilter, includePreviousBalance).apply {
            addClassName("statement-period-controls")
            setWidthFull()
            setWrap(true)
            setAlignItems(FlexComponent.Alignment.CENTER)
        }
        val statementContent = VerticalLayout(periodControls, grid).apply {
            addClassName("statement-main-content")
            setPadding(false)
            setSpacing(true)
            setFlexGrow(1.0, grid)
        }
        val content = HorizontalLayout(filterSidebar, statementContent).apply {
            addClassName("statement-content-layout")
            setWidthFull()
            setAlignItems(FlexComponent.Alignment.START)
        }
        add(actions, content)
        refreshGrid()
    }

    private fun openForm(statement: Statement? = null) {
        createFormDialog(statement).open()
    }

    internal fun createFormDialog(statement: Statement? = null): StatementFormDialog {
        val selectedAccountId = filterSidebar.selectedAccountIds().singleOrNull()
        return StatementFormDialog(
            categoryService.findAll(),
            accountService.findAll(),
            statement,
            selectedAccountId,
            ::saveStatement
        )
    }

    private fun toggleInlineEditor(row: StatementGridRow) {
        grid.setDetailsVisible(row, !grid.isDetailsVisible(row))
    }

    private fun saveStatement(id: Long?, data: StatementFormData): Boolean {
        return try {
            service.save(id, data)
            refreshGrid()
            AppNotification.show("Statement saved")
            true
        } catch (exception: IllegalArgumentException) {
            AppNotification.show(exception.message ?: "Invalid statement")
            false
        } catch (exception: NoSuchElementException) {
            AppNotification.show(exception.message ?: "Statement reference not found")
            false
        }
    }

    private fun consolidateStatement(statement: Statement): Boolean {
        return try {
            service.consolidate(requireNotNull(statement.id))
            refreshGrid()
            AppNotification.show("Statement consolidated")
            true
        } catch (exception: NoSuchElementException) {
            AppNotification.show(exception.message ?: "Statement not found")
            false
        }
    }

    private fun confirmDelete(statement: Statement) {
        val dialog = Dialog()
        dialog.setHeaderTitle("Delete statement")
        dialog.setCloseOnEsc(true)
        dialog.setCloseOnOutsideClick(false)
        dialog.add(
            Paragraph("Delete '${statement.description}' from ${statement.date.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))}?"),
            HorizontalLayout(
                Button("Cancel") { dialog.close() }.apply {
                    addThemeVariants(ButtonVariant.TERTIARY)
                },
                Button("Delete") {
                    deleteStatement(statement)
                    dialog.close()
                }.apply {
                    addThemeVariants(ButtonVariant.ERROR)
                }
            )
        )
        dialog.open()
    }

    internal fun deleteStatement(statement: Statement) {
        try {
            service.delete(requireNotNull(statement.id))
            refreshGrid()
            AppNotification.show("Statement deleted")
        } catch (exception: NoSuchElementException) {
            AppNotification.show(exception.message ?: "Statement not found")
        }
    }

    private fun refreshGrid() {
        val statements = service.findAll()
        filterSidebar.updateAccountBalances(
            homeSummaryService.calculateAccountBalancesById(accounts, statements, LocalDate.now())
        )
        periodFilter.updateOptions(statements)
        val selectedCategoryIds = filterSidebar.selectedCategoryIds()
        val selectedAccountIds = filterSidebar.selectedAccountIds()
        val filteredStatements = statements
            .filterByCategory(selectedCategoryIds)
            .filterByAccount(selectedAccountIds)
        grid.setItems(
            StatementGridRowFactory.create(
                periodFilter.filter(filteredStatements),
                selectedAccountIds.takeIf { it.isNotEmpty() },
                statements.takeIf { includePreviousBalance.value }
            )
        )
    }

    private fun List<Statement>.filterByCategory(selectedCategoryIds: Set<Long>): List<Statement> {
        if (selectedCategoryIds.isEmpty()) return this
        return filter { statement ->
            statement.category?.id in selectedCategoryIds
        }
    }

    private fun List<Statement>.filterByAccount(selectedAccountIds: Set<Long>): List<Statement> {
        if (selectedAccountIds.isEmpty()) return this
        return filter {
            it.account.id in selectedAccountIds || it.destinationAccount?.id in selectedAccountIds
        }
    }

}
