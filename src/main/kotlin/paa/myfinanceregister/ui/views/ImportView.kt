package paa.myfinanceregister.ui.views

import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.upload.Upload
import com.vaadin.flow.router.PageTitle
import com.vaadin.flow.router.Route
import com.vaadin.flow.server.streams.UploadHandler
import jakarta.annotation.security.PermitAll
import paa.myfinanceregister.services.StatementCsvImporter
import paa.myfinanceregister.ui.components.AppNotification
import paa.myfinanceregister.ui.components.ViewTitle
import paa.myfinanceregister.ui.layout.MainLayout
import java.nio.charset.StandardCharsets

private const val MAX_CSV_FILE_SIZE = 5 * 1024 * 1024

@Route(value = "import", layout = MainLayout::class)
@PageTitle("Import data")
@PermitAll
class ImportView(private val importer: StatementCsvImporter) : VerticalLayout() {
    private val status = Paragraph("Select a CSV file to import transactions.")
    private val upload = Upload(
        UploadHandler.inMemory { metadata, data -> importFile(metadata.fileName(), data) }
    ).apply {
        setAcceptedFileExtensions(".csv")
        setMaxFiles(1)
        setMaxFileSize(MAX_CSV_FILE_SIZE)
    }

    init {
        add(
            ViewTitle("Import data"),
            Paragraph("Expected columns: Data Ocorrência, Descrição, Valor, Categoria, Conta."),
            upload,
            status
        )
    }

    private fun importFile(fileName: String, data: ByteArray) {
        if (!fileName.endsWith(".csv", ignoreCase = true)) {
            showError("Select a CSV file.")
            return
        }
        try {
            val count = importer.importCsv(String(data, StandardCharsets.UTF_8))
            status.text = "$count transactions imported."
            AppNotification.show(status.text)
        } catch (exception: IllegalArgumentException) {
            showError(exception.message ?: "The CSV file is invalid.")
        }
    }

    private fun showError(message: String) {
        status.text = message
        AppNotification.show(message)
    }
}
