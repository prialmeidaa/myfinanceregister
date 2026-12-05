package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate

class StatementCsvParserTests {
    @Test
    fun parsesBrazilianDatesValuesAndQuotedFields() {
        val csv = """
            Data Ocorrência;Descrição;Valor;Categoria;Conta
            01/10/2026;"Padaria; Centro";-33,17;Alimentação;Conta principal
            06/10/2026;Salário;3.248,08;Rendimentos;Conta principal
        """.trimIndent()

        val rows = StatementCsvParser.parse(csv)

        assertThat(rows).containsExactly(
            StatementCsvRow(
                LocalDate.of(2026, 10, 1),
                "Padaria; Centro",
                BigDecimal("-33.17"),
                "Alimentação",
                "Conta principal"
            ),
            StatementCsvRow(
                LocalDate.of(2026, 10, 6),
                "Salário",
                BigDecimal("3248.08"),
                "Rendimentos",
                "Conta principal"
            )
        )
    }

    @Test
    fun rejectsMissingHeaders() {
        assertThatThrownBy {
            StatementCsvParser.parse("Data;Descrição;Valor;Categoria;Conta\n01/10/2026;A;1,00;B;C")
        }.isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("CSV is missing required columns")
    }

    @Test
    fun rejectsMalformedDateWithCsvRowNumber() {
        val csv = "Data Ocorrência;Descrição;Valor;Categoria;Conta\n31/02/2026;Item;1,00;Cat;Acc"

        assertThatThrownBy { StatementCsvParser.parse(csv) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("CSV row 2: Date must use dd/MM/yyyy")
    }

    @Test
    fun rejectsNonNumericAmountsWithCsvRowNumber() {
        val csv = "Data Ocorrência;Descrição;Valor;Categoria;Conta\n01/10/2026;Item;abc;Cat;Acc"

        assertThatThrownBy { StatementCsvParser.parse(csv) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("CSV row 2: Amount must use a decimal comma")
    }
}
