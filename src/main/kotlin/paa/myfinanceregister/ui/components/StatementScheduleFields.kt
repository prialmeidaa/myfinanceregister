package paa.myfinanceregister.ui.components

import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.radiobutton.RadioButtonGroup
import com.vaadin.flow.component.textfield.BigDecimalField
import com.vaadin.flow.component.textfield.IntegerField
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementTransactionType
import paa.myfinanceregister.services.StatementSchedule

internal data class StatementScheduleSelection(
    val type: StatementTransactionType,
    val installmentNumber: Int?,
    val installmentCount: Int?
)

internal class StatementScheduleFields(
    statement: Statement?,
    private val amountField: BigDecimalField
) : VerticalLayout() {
    private val typeField = RadioButtonGroup<StatementTransactionType>("Schedule").apply {
        addClassName("statement-inline-editor-horizontal-options")
        setItems(StatementTransactionType.entries)
        setItemLabelGenerator {
            when (it) {
                StatementTransactionType.SINGLE -> "Single transaction"
                StatementTransactionType.RECURRING -> "Recurring"
                StatementTransactionType.INSTALLMENT -> "Installment"
            }
        }
        value = statement?.transactionType ?: StatementTransactionType.SINGLE
    }
    private val installmentNumberField = IntegerField("Installment number").apply {
        min = 1
        max = 99
        value = statement?.seriesIndex ?: 1
        width = "10rem"
        setMaxWidth("10rem")
        addClassName("statement-inline-editor-installment-field")
    }
    private val installmentCountField = IntegerField("Total installments").apply {
        min = 1
        max = 99
        value = statement?.seriesCount ?: 2
        width = "10rem"
        setMaxWidth("10rem")
        addClassName("statement-inline-editor-installment-field")
    }
    private val recurringNote =
        Paragraph("Recurring transactions will continue through the end of the current year.")
    private val installmentTotal = Paragraph().apply {
        addClassName("statement-inline-editor-installment-total")
    }
    private val installmentFields = HorizontalLayout(installmentNumberField, installmentCountField).apply {
        setWidth("21rem")
        setWrap(false)
        setSpacing(false)
        addClassName("statement-inline-editor-installment-fields")
        setFlexGrow(0.0, installmentNumberField, installmentCountField)
    }

    init {
        add(typeField, installmentFields, installmentTotal, recurringNote)
        setWidthFull()
        setPadding(false)
        addClassName("statement-inline-editor-schedule-fields")
        typeField.addValueChangeListener { updateVisibility() }
        installmentCountField.addValueChangeListener { updateInstallmentTotal() }
        amountField.addValueChangeListener { updateInstallmentTotal() }
        updateVisibility()
    }

    fun selection(): StatementScheduleSelection {
        val isInstallment = typeField.value == StatementTransactionType.INSTALLMENT
        return StatementScheduleSelection(
            typeField.value,
            installmentNumberField.value.takeIf { isInstallment },
            installmentCountField.value.takeIf { isInstallment }
        )
    }

    private fun updateVisibility() {
        val installment = typeField.value == StatementTransactionType.INSTALLMENT
        installmentNumberField.isVisible = installment
        installmentCountField.isVisible = installment
        recurringNote.isVisible = typeField.value == StatementTransactionType.RECURRING
        updateInstallmentTotal()
    }

    private fun updateInstallmentTotal() {
        val total = StatementSchedule.installmentTotal(amountField.value, installmentCountField.value)
        installmentTotal.text = total?.let { "Purchase total: $it" }.orEmpty()
        installmentTotal.isVisible = typeField.value == StatementTransactionType.INSTALLMENT && total != null
    }
}
