package paa.myfinanceregister.services

import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

internal data class StatementCsvRow(
    val date: LocalDate,
    val description: String,
    val amount: BigDecimal,
    val category: String,
    val account: String
)

internal object StatementCsvParser {
    private val headers = listOf("data ocorrência", "descrição", "valor", "categoria", "conta")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
        .withResolverStyle(ResolverStyle.STRICT)

    fun parse(content: String): List<StatementCsvRow> {
        val records = StatementCsvRecordReader.read(content.removePrefix("\uFEFF"))
        require(records.isNotEmpty()) { "CSV file is empty" }
        val positions = findHeaderPositions(records.first())
        val rows = records.drop(1).mapIndexedNotNull { index, cells ->
            if (cells.all(String::isBlank)) return@mapIndexedNotNull null
            parseRow(cells, positions, index + 2)
        }
        require(rows.isNotEmpty()) { "CSV file contains no transactions" }
        return rows
    }

    private fun findHeaderPositions(header: List<String>): Map<String, Int> {
        val normalized = header.map { it.trim().lowercase(Locale.ROOT) }
        val missing = headers.filter { it !in normalized }
        require(missing.isEmpty()) { "CSV is missing required columns: ${missing.joinToString()}" }
        return headers.associateWith { normalized.indexOf(it) }
    }

    private fun parseRow(cells: List<String>, positions: Map<String, Int>, rowNumber: Int): StatementCsvRow {
        require(cells.size == positions.size) { rowError(rowNumber, "Unexpected number of columns") }
        val values = headers.associateWith { cells[positions.getValue(it)].trim() }
        val description = values.getValue("descrição")
        val category = values.getValue("categoria")
        val account = values.getValue("conta")
        require(description.isNotBlank()) { rowError(rowNumber, "Description is required") }
        require(category.isNotBlank()) { rowError(rowNumber, "Category is required") }
        require(account.isNotBlank()) { rowError(rowNumber, "Account is required") }
        require(description.length <= 100) { rowError(rowNumber, "Description exceeds 100 characters") }
        require(category.length <= 100) { rowError(rowNumber, "Category exceeds 100 characters") }
        require(account.length <= 50) { rowError(rowNumber, "Account exceeds 50 characters") }
        return StatementCsvRow(
            parseDate(values.getValue("data ocorrência"), rowNumber),
            description,
            parseAmount(values.getValue("valor"), rowNumber),
            category,
            account
        )
    }

    private fun parseDate(value: String, rowNumber: Int): LocalDate = try {
        LocalDate.parse(value, dateFormatter)
    } catch (exception: DateTimeParseException) {
        throw rowError(rowNumber, "Date must use dd/MM/yyyy")
    }

    private fun parseAmount(value: String, rowNumber: Int): BigDecimal = try {
        BigDecimal(value.replace(".", "").replace(',', '.'))
    } catch (exception: NumberFormatException) {
        throw rowError(rowNumber, "Amount must use a decimal comma")
    }

    private fun rowError(rowNumber: Int, message: String) =
        IllegalArgumentException("CSV row $rowNumber: $message")
}
