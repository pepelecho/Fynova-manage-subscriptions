package com.trama.fynova.data.backup

import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import java.time.LocalDateTime

/** Una suscripción dentro de una copia; la imagen de logo (PNG) viaja dentro del archivo. */
data class BackupSubscription(val subscription: Subscription, val logoPng: ByteArray?) {
    // ByteArray no compara por contenido: se hace explícito para poder comparar copias en los tests.
    override fun equals(other: Any?): Boolean =
        other is BackupSubscription && subscription == other.subscription && logoPng.contentEqualsNullable(other.logoPng)

    override fun hashCode(): Int = 31 * subscription.hashCode() + (logoPng?.contentHashCode() ?: 0)

    private fun ByteArray?.contentEqualsNullable(other: ByteArray?): Boolean =
        if (this == null || other == null) this == other else this.contentEquals(other)
}

/** Contenido completo de una copia de seguridad. */
data class BackupFile(
    val version: Int,
    val exportedAt: LocalDateTime,
    val settings: AppSettings,
    val categories: List<Category>,
    val paymentMethods: List<PaymentMethod>,
    val subscriptions: List<BackupSubscription>,
)

/** Motivos por los que un archivo no sirve como copia de Fynova. La interfaz los traduce al idioma del usuario. */
enum class BackupError { NOT_A_BACKUP, NEWER_VERSION, INVALID_VERSION, DAMAGED, DUPLICATE_IDS, INVALID_PRICE, MISSING_NAME, TOO_LARGE, CANNOT_OPEN }

class BackupFormatException(val reason: BackupError, cause: Throwable? = null) : Exception(reason.name, cause)

data class MergeResult(val added: Int, val skipped: Int)
