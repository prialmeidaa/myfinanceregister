package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.button.ButtonVariant
import com.vaadin.flow.component.Component
import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.icon.Icon
import com.vaadin.flow.component.icon.VaadinIcon
import com.vaadin.flow.component.orderedlayout.FlexComponent
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import paa.myfinanceregister.domain.model.Statement

internal object StatementGridStyling {
    fun configure(
        grid: Grid<StatementGridRow>,
        onEdit: (StatementGridRow) -> Unit,
        onDelete: (Statement) -> Unit,
        onConsolidate: (Statement) -> Boolean
    ) {
        grid.addComponentColumn { row ->
            actionButtons(row, onEdit, onDelete, onConsolidate)
        }.addTotalPart().setHeader("Actions").setKey("actions")
            .setWidth(ACTIONS_COLUMN_WIDTH).setFlexGrow(0)
        grid.addColumn(StatementGridRow::date).addTotalPart()
            .setHeader("Date").setWidth(DATE_COLUMN_WIDTH).setFlexGrow(0)
        grid.addColumn(StatementGridRow::description).addTotalPart()
            .setHeader("Description").setAutoWidth(true)
        grid.addColumn(StatementGridRow::category).addTotalPart()
            .setHeader("Category").setAutoWidth(true)
        grid.addColumn(StatementGridRow::account)
            .setPartNameGenerator(::accountCellParts)
            .setHeader("Account").setAutoWidth(true)
        grid.addColumn { row -> StatementGridRowFactory.formatAmount(row.amount) }
            .setHeader("Amount")
            .setWidth(AMOUNT_COLUMN_WIDTH)
            .setFlexGrow(0)
            .setPartNameGenerator(::amountCellParts)
        grid.setPartNameGenerator(::rowParts)
        grid.setSizeFull()
    }

    private fun actionButtons(
        row: StatementGridRow,
        onEdit: (StatementGridRow) -> Unit,
        onDelete: (Statement) -> Unit,
        onConsolidate: (Statement) -> Boolean
    ): HorizontalLayout {
        val target = row.consolidationTarget ?: return HorizontalLayout()
        val components = mutableListOf<Component>(consolidationControl(row, target, onConsolidate))
        row.statement?.let { components.addAll(statementButtons(row, it, onEdit, onDelete)) }
        return HorizontalLayout(*components.toTypedArray()).apply {
            setSpacing(false)
            setAlignItems(FlexComponent.Alignment.CENTER)
        }
    }

    private fun consolidationControl(
        row: StatementGridRow,
        statement: Statement,
        onConsolidate: (Statement) -> Boolean
    ): Component {
        if (row.consolidated) {
            return VaadinIcon.CHECK.create().apply {
                setSize(ACTION_ICON_SIZE)
                element.setAttribute("aria-label", "Consolidated: ${statement.description}")
                style.set("color", "var(--aura-green-text)")
            }
        }
        return Checkbox().apply {
            setAriaLabel("Mark ${statement.description} as consolidated")
            setTooltipText("Mark as consolidated")
            addValueChangeListener { event ->
                if (event.value && !onConsolidate(statement)) value = false
            }
        }
    }

    private fun statementButtons(
        row: StatementGridRow,
        statement: Statement,
        onEdit: (StatementGridRow) -> Unit,
        onDelete: (Statement) -> Unit
    ): List<Button> {
        val description = statement.description
        return listOf(
            Button(VaadinIcon.PENCIL.create().apply { setSize(ACTION_ICON_SIZE) }) { onEdit(row) }
                .apply {
                    setAriaLabel("Edit $description")
                    setTooltipText("Edit $description")
                    addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL)
                },
            Button(VaadinIcon.CLOSE.create().apply { setSize(ACTION_ICON_SIZE) }) { onDelete(statement) }
                .apply {
                    setAriaLabel("Delete $description")
                    setTooltipText("Delete $description")
                    addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL)
                }
        )
    }

    fun amountCellParts(row: StatementGridRow): String {
        val amountPart = when (row.amount.signum()) {
            -1 -> "statement-amount-negative"
            1 -> "statement-amount-positive"
            else -> "statement-amount-neutral"
        }
        return listOfNotNull(
            totalCellPart(row),
            amountPart,
            transactionStateCellPart(row)
        ).joinToString(" ")
    }

    fun accountCellParts(row: StatementGridRow): String =
        listOfNotNull(
            totalCellPart(row),
            if (row.totalType == StatementTotalType.DAILY) "statement-total-label" else null,
            transactionStateCellPart(row)
        ).joinToString(" ")

    fun rowParts(row: StatementGridRow): String? =
        transactionStateCellPart(row)

    private fun transactionStateCellPart(row: StatementGridRow): String? {
        if (row.totalType != null) return null
        return if (row.consolidated) "statement-consolidated" else "statement-pending"
    }

    private fun Grid.Column<StatementGridRow>.addTotalPart(): Grid.Column<StatementGridRow> =
        setPartNameGenerator { row ->
            listOfNotNull(totalCellPart(row), transactionStateCellPart(row)).joinToString(" ")
                .ifEmpty { null }
        }

    private fun totalCellPart(row: StatementGridRow): String? =
        when (row.totalType) {
            StatementTotalType.DAILY -> "statement-total"
            null -> null
        }

    private const val ACTION_ICON_SIZE = "14px"
    private const val ACTIONS_COLUMN_WIDTH = "140px"
    private const val DATE_COLUMN_WIDTH = "120px"
    private const val AMOUNT_COLUMN_WIDTH = "140px"
}
