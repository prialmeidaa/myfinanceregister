package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.upload.Upload
import com.vaadin.flow.router.PageTitle
import com.vaadin.flow.router.Route
import jakarta.annotation.security.PermitAll
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import paa.myfinanceregister.services.StatementCsvImporter
import paa.myfinanceregister.ui.components.ViewTitle
import paa.myfinanceregister.ui.layout.MainLayout

class ImportViewTests {
    @Test
    fun importViewIsRoutedInTheSharedLayoutAndAcceptsOnlyOneCsv() {
        val view = ImportView(Mockito.mock(StatementCsvImporter::class.java))
        val upload = view.children.toList().filterIsInstance<Upload>().single()
        val route = ImportView::class.java.getAnnotation(Route::class.java)

        assertThat(route.value).isEqualTo("import")
        assertThat(route.layout.java).isEqualTo(MainLayout::class.java)
        assertThat(ImportView::class.java.getAnnotation(PageTitle::class.java).value).isEqualTo("Import data")
        assertThat(ImportView::class.java.isAnnotationPresent(PermitAll::class.java)).isTrue()
        assertThat(view.children.toList().filterIsInstance<ViewTitle>().single().text).isEqualTo("Import data")
        assertThat(upload.acceptedFileExtensions).containsExactly(".csv")
        assertThat(upload.maxFiles).isEqualTo(1)
        assertThat(view.children.toList().filterIsInstance<Paragraph>())
            .anyMatch { it.text.contains("Data Ocorrência") }
    }
}
