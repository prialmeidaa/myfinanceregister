package paa.myfinanceregister.domain.repository

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.transaction.annotation.Transactional
import paa.myfinanceregister.domain.model.Account

@SpringBootTest
@Transactional
class AccountRepositoryTests @Autowired constructor(
    private val repository: AccountRepository
) {
    @Test
    fun persistsAccountsAndOrdersThemByDescriptionIncludingInactiveAccounts() {
        val wallet = repository.save(Account(description = "Wallet", active = false))
        val checking = repository.save(Account(description = "Checking"))

        val accounts = repository.findAllByOrderByDescriptionAsc()
            .filter { it.id == checking.id || it.id == wallet.id }

        assertThat(accounts.map { it.description }).containsExactly("Checking", "Wallet")
        assertThat(accounts.map { it.active }).containsExactly(true, false)
    }
}
