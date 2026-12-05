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
        val entries = StatementCsvTransferPairer.pair(StatementCsvParser.parse(content))
        val categories = categoryRepository.findAllByOrderByDescriptionAsc().associateByTo(mutableMapOf()) {
            key(it.description)
        }
        val accounts = accountRepository.findAllByOrderByDescriptionAsc().associateByTo(mutableMapOf()) {
            key(it.description)
        }
        entries.forEach { entry -> saveEntry(entry, categories, accounts) }
        return entries.size
    }

    private fun saveEntry(
        entry: StatementCsvImportEntry,
        categories: MutableMap<String, Category>,
        accounts: MutableMap<String, Account>
    ) {
        val row = entry.row
        val account = findOrCreateAccount(row.account, accounts)
        val category = if (entry.isTransfer) null else findOrCreateCategory(row.category, categories)
        val destination = entry.destinationAccount?.let { findOrCreateAccount(it, accounts) }
        val amount = if (entry.isTransfer) row.amount.abs() else row.amount
        val kind = when {
            entry.isTransfer -> StatementKind.TRANSFER
            row.amount.signum() < 0 -> StatementKind.EXPENSE
            else -> StatementKind.INCOME
        }
        statementRepository.save(
            Statement(
                date = row.date,
                description = row.description,
                category = category,
                account = account,
                destinationAccount = destination,
                amount = amount,
                kind = kind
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
