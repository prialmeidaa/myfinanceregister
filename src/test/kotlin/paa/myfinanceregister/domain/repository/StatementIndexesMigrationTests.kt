package paa.myfinanceregister.domain.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.sql.DriverManager

class StatementIndexesMigrationTests {
    @Test
    fun createsIndexesForStatementQueriesAndAccountOrdering() {
        DriverManager.getConnection("jdbc:h2:mem:statement_indexes;MODE=PostgreSQL").use { connection ->
            connection.createStatement().use { sql ->
                sql.execute("CREATE TABLE account (id BIGINT PRIMARY KEY, description VARCHAR(50), active BOOLEAN)")
                sql.execute(
                    "CREATE TABLE statement (id BIGINT PRIMARY KEY, date DATE, account_id BIGINT, " +
                        "destination_account_id BIGINT, category_id BIGINT, series_id VARCHAR(36), series_index INTEGER)"
                )
                val migration = requireNotNull(
                    javaClass.getResource("/db/postgresql/migrations/002-add-performance-indexes.sql")
                ).openStream().bufferedReader().use { it.readText() }
                migration.split(';').map(String::trim).filter(String::isNotEmpty).forEach(sql::execute)
            }

            assertThat(indexNames(connection, "STATEMENT"))
                .contains(
                    "IDX_STATEMENT_DATE",
                    "IDX_STATEMENT_ACCOUNT_DATE",
                    "IDX_STATEMENT_DESTINATION_ACCOUNT_DATE",
                    "IDX_STATEMENT_CATEGORY",
                    "IDX_STATEMENT_SERIES_INDEX"
                )
            assertThat(indexNames(connection, "ACCOUNT")).contains("IDX_ACCOUNT_DESCRIPTION")
        }
    }

    private fun indexNames(connection: java.sql.Connection, table: String): Set<String> =
        connection.metaData.getIndexInfo(null, null, table, false, false).use { indexes ->
            buildSet {
                while (indexes.next()) {
                    indexes.getString("INDEX_NAME")?.let(::add)
                }
            }
        }
}
