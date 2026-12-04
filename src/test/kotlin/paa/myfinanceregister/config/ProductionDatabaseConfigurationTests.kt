package paa.myfinanceregister.config

import com.zaxxer.hikari.HikariDataSource
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import paa.myfinanceregister.domain.repository.AccountRepository
import paa.myfinanceregister.domain.repository.CategoryRepository
import paa.myfinanceregister.domain.repository.StatementRepository

@SpringBootTest(
    properties = [
        "DB_URL=jdbc:h2:mem:production-profile;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "DB_USERNAME=sa",
        "DB_PASSWORD="
    ]
)
@ActiveProfiles("prod")
class ProductionDatabaseConfigurationTests @Autowired constructor(
    private val dataSource: HikariDataSource,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val statementRepository: StatementRepository
) {
    @Test
    fun usesEnvironmentDatabaseSettingsAndThirtySecondConnectionTimeout() {
        assertThat(dataSource.jdbcUrl)
            .isEqualTo("jdbc:h2:mem:production-profile;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
        assertThat(dataSource.username).isEqualTo("sa")
        assertThat(dataSource.connectionTimeout).isEqualTo(CONNECTION_TIMEOUT_MILLIS)
        assertThat(dataSource.dataSourceProperties)
            .containsEntry("sslmode", "require")
            .containsEntry("channelBinding", "require")
    }

    @Test
    fun doesNotLoadInitialDataInProductionProfile() {
        assertThat(accountRepository.count()).isZero()
        assertThat(categoryRepository.count()).isZero()
        assertThat(statementRepository.count()).isZero()
    }

    private companion object {
        const val CONNECTION_TIMEOUT_MILLIS = 30_000L
    }
}
