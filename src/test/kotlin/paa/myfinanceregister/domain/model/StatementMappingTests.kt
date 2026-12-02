package paa.myfinanceregister.domain.model

import jakarta.persistence.Column
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StatementMappingTests {
    @Test
    fun definesExplicitLengthsForStatementStringColumns() {
        val description = columnFor("description")
        val kind = columnFor("kind")
        val transactionType = columnFor("transactionType")
        val seriesId = columnFor("seriesId")

        assertThat(description.length).isEqualTo(Statement.MAX_DESCRIPTION_LENGTH)
        assertThat(kind.length).isEqualTo(Statement.MAX_KIND_LENGTH)
        assertThat(transactionType.length).isEqualTo(Statement.MAX_TRANSACTION_TYPE_LENGTH)
        assertThat(seriesId.length).isEqualTo(Statement.MAX_SERIES_ID_LENGTH)
        assertThat(Statement.MAX_KIND_LENGTH).isEqualTo(StatementKind.values().maxOf { it.name.length })
        assertThat(Statement.MAX_TRANSACTION_TYPE_LENGTH)
            .isEqualTo(StatementTransactionType.values().maxOf { it.name.length })
    }

    private fun columnFor(fieldName: String): Column {
        return Statement::class.java.getDeclaredField(fieldName).getAnnotation(Column::class.java)
    }
}
