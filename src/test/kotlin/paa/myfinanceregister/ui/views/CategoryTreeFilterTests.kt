package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.details.Details
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import paa.myfinanceregister.domain.model.Category

class CategoryTreeFilterTests {
    @Test
    fun selectingParentIncludesDescendantsAndUncheckingChildKeepsOnlyMarkedCategories() {
        val parent = Category(1, "Household")
        val child = Category(2, "Utilities", parent)
        val leaf = Category(3, "Electricity", child)
        val filter = CategoryTreeFilter(listOf(parent, child, leaf)) {}

        filter.checkboxFor(1).value = true
        assertThat(filter.selectedCategoryIds()).containsExactlyInAnyOrder(1, 2, 3)

        filter.checkboxFor(2).value = false

        assertThat(filter.selectedCategoryIds()).containsExactly(1)
        assertThat(filter.checkboxFor(1).isIndeterminate).isTrue()
        assertThat(filter.checkboxFor(1).value).isFalse()
        assertThat(filter.checkboxFor(3).value).isFalse()

        filter.checkboxFor(1).value = true

        assertThat(filter.selectedCategoryIds()).containsExactlyInAnyOrder(1, 2, 3)
    }

    @Test
    fun parentCategoriesCanExpandAndCollapseTheirChildren() {
        val parent = Category(1, "Household")
        val child = Category(2, "Utilities", parent)
        val filter = CategoryTreeFilter(listOf(parent, child)) {}
        val details = filter.children.toList().filterIsInstance<HorizontalLayout>().single()
            .children.toList().filterIsInstance<Details>().single()

        assertThat(details.isOpened).isFalse()
        details.isOpened = true
        assertThat(details.isOpened).isTrue()
    }
}
