package paa.myfinanceregister.services

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.AccountRepository
import paa.myfinanceregister.domain.repository.CategoryRepository
import paa.myfinanceregister.domain.repository.StatementRepository
import java.util.Locale

@Service
class StatementCsvImporter(
    private val statementRepository: StatementRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository
) {
    @Transactional
    fun importCsv(content: String): Int {
        val rows = StatementCsvParser.parse(content)
        val categories = categoryRepository.findAllByOrderByDescriptionAsc().associateByTo(mutableMapOf()) {
            key(it.description)
        }
        val accounts = accountRepository.findAllByOrderByDescriptionAsc().associateByTo(mutableMapOf()) {
            key(it.description)
        }
        rows.forEach { row -> saveRow(row, categories, accounts) }
        return rows.size
    }

    private fun saveRow(
        row: StatementCsvRow,
        categories: MutableMap<String, Category>,
        accounts: MutableMap<String, Account>
    ) {
        val category = findOrCreateCategory(row.category, categories)
        val account = findOrCreateAccount(row.account, accounts)
        statementRepository.save(
            Statement(
                date = row.date,
                description = row.description,
                category = category,
                account = account,
                amount = row.amount,
                kind = if (row.amount.signum() < 0) StatementKind.EXPENSE else StatementKind.INCOME
            )
        )
    }

    private fun findOrCreateCategory(description: String, categories: MutableMap<String, Category>): Category {
        val key = key(description)
        return categories[key] ?: categoryRepository.save(Category(description = description)).also {
            categories[key] = it
        }
    }

    private fun findOrCreateAccount(description: String, accounts: MutableMap<String, Account>): Account {
        val key = key(description)
        return accounts[key] ?: accountRepository.save(Account(description = description)).also {
            accounts[key] = it
        }
    }

    private fun key(description: String) = description.trim().lowercase(Locale.ROOT)
}
