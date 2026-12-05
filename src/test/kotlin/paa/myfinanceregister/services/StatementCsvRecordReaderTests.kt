package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class StatementCsvRecordReaderTests {
    @Test
    fun readsQuotedDelimitersEscapedQuotesAndNewlines() {
        val records = StatementCsvRecordReader.read("A;B\r\n\"one; two\";\"a \"\"quote\"\"\nand line\"\r\n")

        assertThat(records).containsExactly(
            listOf("A", "B"),
            listOf("one; two", "a \"quote\"\nand line")
        )
    }

    @Test
    fun rejectsUnclosedQuotedFields() {
        assertThatThrownBy { StatementCsvRecordReader.read("A;B\n\"unclosed;value") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("CSV contains an unclosed quoted field")
    }
}
