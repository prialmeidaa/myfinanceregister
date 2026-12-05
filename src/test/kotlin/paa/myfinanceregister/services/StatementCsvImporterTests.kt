package paa.myfinanceregister.services

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito
import paa.myfinanceregister.domain.model.Account
import paa.myfinanceregister.domain.model.Category
import paa.myfinanceregister.domain.model.Statement
import paa.myfinanceregister.domain.model.StatementKind
import paa.myfinanceregister.domain.repository.AccountRepository
import paa.myfinanceregister.domain.repository.CategoryRepository
import paa.myfinanceregister.domain.repository.StatementRepository
import java.math.BigDecimal

class StatementCsvImporterTests {
    private val statements = Mockito.mock(StatementRepository::class.java)
    private val categories = Mockito.mock(CategoryRepository::class.java)
    private val accounts = Mockito.mock(AccountRepository::class.java)
    private val importer = StatementCsvImporter(statements, categories, accounts)

    @Test
    fun createsMissingReferencesBeforeSavingAllRowsAndPreservesAmountSign() {
        Mockito.`when`(categories.findAllByOrderByDescriptionAsc()).thenReturn(emptyList())
        Mockito.`when`(accounts.findAllByOrderByDescriptionAsc()).thenReturn(emptyList())
        Mockito.`when`(categories.save(Mockito.any(Category::class.java))).thenAnswer { it.arguments[0] }
        Mockito.`when`(accounts.save(Mockito.any(Account::class.java))).thenAnswer { it.arguments[0] }
        Mockito.`when`(statements.save(Mockito.any(Statement::class.java))).thenAnswer { it.arguments[0] }
        val csv = """Data Ocorrência;Descrição;Valor;Categoria;Conta
            |01/10/2026;Almoço;-33,17;Alimentação;Conta nova
            |02/10/2026;Salário;3.248,08;Alimentação;Conta nova""".trimMargin()

        val imported = importer.importCsv(csv)

        assertThat(imported).isEqualTo(2)
        Mockito.verify(categories).save(Mockito.any(Category::class.java))
        Mockito.verify(accounts).save(Mockito.any(Account::class.java))
        val ordered = Mockito.inOrder(categories, accounts, statements)
        ordered.verify(accounts).save(Mockito.any(Account::class.java))
        ordered.verify(categories).save(Mockito.any(Category::class.java))
        ordered.verify(statements, Mockito.times(2)).save(Mockito.any(Statement::class.java))
        val captor = ArgumentCaptor.forClass(Statement::class.java)
        Mockito.verify(statements, Mockito.times(2)).save(captor.capture())
        assertThat(captor.allValues.map { it.amount }).containsExactly(
            BigDecimal("-33.17"),
            BigDecimal("3248.08")
        )
        assertThat(captor.allValues.map { it.kind })
            .containsExactly(StatementKind.EXPENSE, StatementKind.INCOME)
        assertThat(captor.allValues.map { it.category?.description }).containsOnly("Alimentação")
        assertThat(captor.allValues.map { it.account.description }).containsOnly("Conta nova")
    }

    @Test
    fun reusesExistingReferencesWithoutCreatingDuplicates() {
        val category = Category(1, "Alimentação")
        val account = Account(2, "Conta")
        Mockito.`when`(categories.findAllByOrderByDescriptionAsc()).thenReturn(listOf(category))
        Mockito.`when`(accounts.findAllByOrderByDescriptionAsc()).thenReturn(listOf(account))
        Mockito.`when`(statements.save(Mockito.any(Statement::class.java))).thenAnswer { it.arguments[0] }

        importer.importCsv(
            "Data Ocorrência;Descrição;Valor;Categoria;Conta\n01/10/2026;Café;2,56;alimentação;conta"
        )

        Mockito.verify(categories, Mockito.never()).save(Mockito.any(Category::class.java))
        Mockito.verify(accounts, Mockito.never()).save(Mockito.any(Account::class.java))
        val captor = ArgumentCaptor.forClass(Statement::class.java)
        Mockito.verify(statements).save(captor.capture())
        assertThat(captor.value.category).isSameAs(category)
        assertThat(captor.value.account).isSameAs(account)
    }

    @Test
    fun invalidCsvDoesNotCreateReferencesOrPersistTransactions() {
        val csv = """Data Ocorrência;Descrição;Valor;Categoria;Conta
            |01/10/2026;Válida;1,00;Categoria;Conta
            |31/02/2026;Inválida;2,00;Categoria;Conta""".trimMargin()

        org.assertj.core.api.Assertions.assertThatThrownBy { importer.importCsv(csv) }
            .isInstanceOf(IllegalArgumentException::class.java)

        Mockito.verifyNoInteractions(categories, accounts, statements)
    }

    @Test
    fun importsTransferRowsAsOneTransferWithoutCreatingTransferCategory() {
        Mockito.`when`(categories.findAllByOrderByDescriptionAsc()).thenReturn(emptyList())
        Mockito.`when`(accounts.findAllByOrderByDescriptionAsc()).thenReturn(emptyList())
        Mockito.`when`(accounts.save(Mockito.any(Account::class.java))).thenAnswer { it.arguments[0] }
        Mockito.`when`(statements.save(Mockito.any(Statement::class.java))).thenAnswer { it.arguments[0] }
        val csv = """Data Ocorrência;Descrição;Valor;Categoria;Conta
            |01/10/2026;Entre contas;-1.550,00;Transferência;Itau
            |01/10/2026;Entre contas;1.550,00;Transferência;Caixa""".trimMargin()

        val imported = importer.importCsv(csv)

        assertThat(imported).isEqualTo(1)
        Mockito.verify(categories, Mockito.never()).save(Mockito.any(Category::class.java))
        Mockito.verify(accounts, Mockito.times(2)).save(Mockito.any(Account::class.java))
        val captor = ArgumentCaptor.forClass(Statement::class.java)
        Mockito.verify(statements).save(captor.capture())
        assertThat(captor.value.kind).isEqualTo(StatementKind.TRANSFER)
        assertThat(captor.value.category).isNull()
        assertThat(captor.value.account.description).isEqualTo("Itau")
        assertThat(captor.value.destinationAccount?.description).isEqualTo("Caixa")
        assertThat(captor.value.amount).isEqualByComparingTo("1550.00")
    }

    @Test
    fun rejectsTransferRowsWithoutMatchingCreditAndDebitBeforePersisting() {
        val csv = """Data Ocorrência;Descrição;Valor;Categoria;Conta
            |01/10/2026;Entre contas;-1.550,00;Transferência;Itau""".trimMargin()

        org.assertj.core.api.Assertions.assertThatThrownBy { importer.importCsv(csv) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessage("Each Transferência requires matching debit and credit rows")

        Mockito.verifyNoInteractions(categories, accounts, statements)
    }
}
