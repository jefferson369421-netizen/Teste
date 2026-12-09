package com.example.core.config

/**
 * Constantes globais e regras de negócio estruturais do Controle de Transferências.
 */
object AppConfig {
    const val DEFAULT_ORIGIN = "Loja 08"
    const val DEFAULT_ROOM_NAME = "Sala Principal"

    const val MAX_HISTORY_ENTRIES = 200
    const val MAX_UNDO_BACKUPS = 15
    const val MAX_VARIATION_ALERTS = 150
    const val MAX_AUDIT_LOGS = 500
    const val MAX_PREVIEW_IMPORT_ITEMS = 30
    const val MAX_JSON_IMPORT_BYTES = 15L * 1024L * 1024L

    const val MIN_GUARD_PASSWORD_LENGTH = 4
    const val PIN_LENGTH = 4

    const val SYNC_DEBOUNCE_MS = 900L
    const val SCANNER_DEBOUNCE_MS = 1100L
}
