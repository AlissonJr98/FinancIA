package com.financia.app.core.notifications

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class PendingBankCapture(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amount: Double,
    val type: String,
    val category: String,
    val paymentMethod: String,
    val accountName: String,
    val rawMessage: String,
    val capturedAt: Long = System.currentTimeMillis(),
    val installmentCount: Int = 1,
    val isRecurring: Boolean = false
)

/**
 * Fila persistente de revisão para notificações bancárias (Pix/Compras).
 * Permite ao usuário confirmar ou descartar lançamentos capturados no Início sem sujar o extrato.
 */
@Singleton
class PendingBankCaptureStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _pendingFlow = MutableStateFlow(loadAll())
    val pendingCaptures: StateFlow<List<PendingBankCapture>> = _pendingFlow.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_QUEUE_JSON) {
            _pendingFlow.value = loadAll()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    @Synchronized
    fun enqueue(capture: PendingBankCapture) {
        val current = loadAll().toMutableList()
        val isDuplicate = current.any {
            it.rawMessage == capture.rawMessage &&
                kotlin.math.abs(it.capturedAt - capture.capturedAt) < 30_000L
        }
        if (isDuplicate) return
        current.add(0, capture)
        val trimmed = current.take(MAX_ITEMS)
        saveAll(trimmed)
    }

    @Synchronized
    fun remove(captureId: String) {
        val updated = loadAll().filterNot { it.id == captureId }
        saveAll(updated)
    }

    @Synchronized
    fun clearAll() {
        saveAll(emptyList())
    }

    private fun loadAll(): List<PendingBankCapture> {
        val raw = prefs.getString(KEY_QUEUE_JSON, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<PendingBankCapture>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun saveAll(list: List<PendingBankCapture>) {
        val encoded = json.encodeToString(list)
        prefs.edit().putString(KEY_QUEUE_JSON, encoded).apply()
        _pendingFlow.value = list
    }

    companion object {
        private const val PREFS_NAME = "financia_bank_capture_queue"
        private const val KEY_QUEUE_JSON = "pending_bank_captures_json"
        private const val MAX_ITEMS = 30
    }
}
