package paa.myfinanceregister.domain.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import java.math.BigDecimal
import java.time.LocalDate

enum class StatementTransactionType {
    SINGLE,
    RECURRING,
    INSTALLMENT
}

enum class StatementKind {
    INCOME,
    EXPENSE,
    TRANSFER
}

@Entity
class Statement(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(nullable = false)
    var date: LocalDate = LocalDate.now(),
    @Column(nullable = false, length = MAX_DESCRIPTION_LENGTH)
    var description: String = "",
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    var category: Category? = Category(),
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    var account: Account = Account(),
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_account_id")
    var destinationAccount: Account? = null,
    @Column(nullable = false, precision = 19, scale = 2)
    var amount: BigDecimal = BigDecimal.ZERO,
    @Enumerated(EnumType.STRING)
    @Column(length = MAX_KIND_LENGTH)
    var kind: StatementKind? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = MAX_TRANSACTION_TYPE_LENGTH)
    var transactionType: StatementTransactionType = StatementTransactionType.SINGLE,
    @Column(length = MAX_SERIES_ID_LENGTH)
    var seriesId: String? = null,
    var seriesIndex: Int? = null,
    var seriesCount: Int? = null,
    @Column(nullable = false)
    var consolidated: Boolean = false
) {
    companion object {
        const val MAX_DESCRIPTION_LENGTH = 100
        const val MAX_KIND_LENGTH = 8
        const val MAX_TRANSACTION_TYPE_LENGTH = 11
        const val MAX_SERIES_ID_LENGTH = 36
    }
}
