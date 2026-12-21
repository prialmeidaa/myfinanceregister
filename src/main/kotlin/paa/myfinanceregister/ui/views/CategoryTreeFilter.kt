package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.checkbox.Checkbox
import com.vaadin.flow.component.details.Details
import com.vaadin.flow.component.details.DetailsVariant
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import paa.myfinanceregister.domain.model.Category

internal class CategoryTreeFilter(
    categories: List<Category>,
    private val onSelectionChanged: () -> Unit
) : VerticalLayout() {
    private val selectedIds = mutableSetOf<Long>()
    private val checkboxes = mutableMapOf<Long, Checkbox>()
    private val subtreeIds = mutableMapOf<Long, Set<Long>>()
    private val childrenByParentId = categories.filter { it.id != null }.groupBy { it.rootCategory?.id }
    private var synchronizing = false

    init {
        addClassName("statement-category-tree")
        setPadding(false)
        setSpacing(false)
        childrenByParentId[null].orEmpty().forEach { add(createCategoryRow(it)) }
    }

    fun selectedCategoryIds(): Set<Long> = selectedIds.toSet()

    internal fun checkboxFor(categoryId: Long): Checkbox = checkboxes.getValue(categoryId)

    private fun createCategoryRow(category: Category): Component {
        val categoryId = requireNotNull(category.id)
        val childCategories = childrenByParentId[categoryId].orEmpty()
        val childRows = childCategories.map(::createCategoryRow)
        val childIds = childCategories.flatMap { subtreeIds.getValue(requireNotNull(it.id)) }
        val categorySubtreeIds = (childIds + categoryId).toSet()
        subtreeIds[categoryId] = categorySubtreeIds

        val checkbox = Checkbox().apply {
            setAriaLabel("Select ${category.description}")
            addValueChangeListener { event ->
                if (!synchronizing) updateSelection(categorySubtreeIds, event.value)
            }
        }
        checkboxes[categoryId] = checkbox

        val row = HorizontalLayout(checkbox).apply {
            addClassName("statement-category-row")
            setPadding(false)
            setSpacing(false)
        }
        if (childRows.isEmpty()) {
            checkbox.label = category.description
        } else {
            val children = VerticalLayout().apply {
                addClassName("statement-category-children")
                setPadding(false)
                setSpacing(false)
                add(*childRows.toTypedArray())
            }
            row.add(Details(category.description, children).apply {
                addThemeVariants(DetailsVariant.SMALL)
            })
        }
        return row
    }

    private fun updateSelection(categoryIds: Set<Long>, selected: Boolean) {
        categoryIds.forEach { categoryId ->
            if (selected) selectedIds.add(categoryId) else selectedIds.remove(categoryId)
        }
        refreshCheckboxStates()
        onSelectionChanged()
    }

    private fun refreshCheckboxStates() {
        synchronizing = true
        try {
            checkboxes.forEach { (categoryId, checkbox) ->
                val selectedCount = subtreeIds.getValue(categoryId).count(selectedIds::contains)
                val isFullySelected = selectedCount == subtreeIds.getValue(categoryId).size
                checkbox.value = isFullySelected
                checkbox.isIndeterminate = selectedCount > 0 &&
                    !isFullySelected
            }
        } finally {
            synchronizing = false
        }
    }
}
