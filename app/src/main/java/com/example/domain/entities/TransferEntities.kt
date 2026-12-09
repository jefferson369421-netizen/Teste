package com.example.domain.entities

import com.example.core.config.AppConfig
import kotlinx.serialization.Serializable

@Serializable
enum class ItemStatus {
    NORMAL,
    CRITICO,
}

@Serializable
enum class ConferenceState {
    PENDENTE,
    CONFERIDO,
}

@Serializable
enum class TransferStatus {
    ATIVA,
    FINALIZADA,
    SOMENTE_LEITURA,
}

enum class FilterMode {
    ALL,
    CRITICO,
    NORMAL,
    DIFF,
}

enum class SortMode {
    DEFAULT,
    LAST_DONE_TOP,
    CRIT_FIRST,
    NAME_ASC,
    CODE_ASC,
    DIFF_FIRST,
}

@Serializable
enum class SaveButtonSize {
    COMPACT,
    NORMAL,
    LARGE,
}

@Serializable
enum class SaveButtonPosition {
    LEFT,
    CENTER,
    RIGHT,
}

@Serializable
enum class SaveButtonVerticalPosition(val displayName: String) {
    TOP("Acima (- +)"),
    INLINE("Mesma Linha"),
    BOTTOM("Abaixo (- +)"),
}

@Serializable
enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

@Serializable
enum class ThemePalette(val displayName: String) {
    INDIGO_TECH("Padrão Azul/Índigo"),
    OCEAN("Oceano"),
    EMERALD("Esmeralda"),
    AMBER("Âmbar"),
    CRIMSON("Carmesim"),
    AMETHYST("Ametista"),
    GRAPHITE("Grafite"),
    TURQUOISE("Turquesa"),
    ORANGE("Laranja"),
}

@Serializable
enum class ActionButtonColor(val displayName: String) {
    THEME_DEFAULT("Padrão do Tema"),
    GREEN("Verde"),
    BLUE("Azul"),
    INDIGO("Índigo"),
    TEAL("Turquesa"),
    AMBER("Âmbar"),
    ORANGE("Laranja"),
    PURPLE("Roxo"),
    CRIMSON("Carmesim"),
}

@Serializable
data class TransferSession(
    val id: String,
    val number: String = "",
    val origin: String = AppConfig.DEFAULT_ORIGIN,
    val destination: String = "",
    val responsible: String = "",
    val roomName: String = AppConfig.DEFAULT_ROOM_NAME,
    val createdDate: String = "",
    val createdTime: String = "",
    val startedAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long? = null,
    val status: TransferStatus = TransferStatus.ATIVA,
)

@Serializable
data class TransferItem(
    val id: String,
    val transferId: String,
    val code: String,
    val barcodes: List<String> = emptyList(),
    val description: String,
    val stockOrigin: Int = 0,
    val stockDestination: Int = 0,
    val expectedQty: Int,
    val countedQty: Int = 0,
    val status: ItemStatus = ItemStatus.NORMAL,
    val conferenceState: ConferenceState = ConferenceState.PENDENTE,
    val sequenceOrder: Int? = null,
    val isOutOfList: Boolean = false,
    val variationNote: String? = null,
    val displayOrder: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val difference: Int
        get() = countedQty - expectedQty

    val hasDivergence: Boolean
        get() = conferenceState == ConferenceState.CONFERIDO && difference != 0
}

@Serializable
data class EanCatalogEntry(
    val barcode: String,
    val itemCode: String,
    val description: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class SnapshotBackup(
    val id: String,
    val transferId: String,
    val label: String,
    val createdAtMillis: Long,
    val payloadJson: String,
)

@Serializable
data class VariationAlert(
    val id: String,
    val transferId: String,
    val itemCode: String,
    val description: String,
    val detectedCategory: String,
    val confirmedVariation: String? = null,
    val isOutOfList: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class AuditLogEntry(
    val id: String,
    val transferId: String,
    val action: String,
    val details: String,
    val source: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
enum class BeepSoundProfile(
    val displayName: String,
    val subtitle: String,
) {
    BIP_CAIXA("Bip Caixa", "Tom clássico de ponto de venda (PDV)"),
    BIP_MERCADO("Bip Mercado", "Bip claro e agudo de supermercado"),
    BIP_SCANNER_LASER("Bip Scanner Laser", "Varredura rápida estilo leitor óptico"),
    BIP_CURTO("Bip Curto", "Pulso seco ultracurto de 85 ms"),
    BIP_METALICO("Bip Metálico", "Timbre metálico cristalino de alta projeção"),
    BIP_MODERNO("Bip Moderno", "Toque harmônico suave de nova geração"),
    BIP_INDUSTRIAL("Bip Industrial", "Alta potência acústica para galpões e docas"),
}

@Serializable
enum class HardwareScannerBeepMode(
    val displayName: String,
    val subtitle: String,
) {
    READER_ONLY(
        "Usar apenas o bip do leitor",
        "Silencia o som do app ao usar leitor Bluetooth/USB (Zebra, Honeywell, Elgin, Datalogic)",
    ),
    APP_ONLY(
        "Usar apenas o bip do aplicativo",
        "App emite o bip escolhido mesmo nas leituras via teclado HID",
    ),
    BOTH(
        "Usar ambos",
        "Mantém o som do leitor físico e o bip do aplicativo juntos",
    ),
    MUTE_ALL(
        "Desativar todos os bipes",
        "Sem áudio do app; mantém apenas o flash visual na tela e avisos",
    ),
}

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palette: ThemePalette = ThemePalette.INDIGO_TECH,
    val fontScale: Float = 1.0f,
    val saveButtonSize: SaveButtonSize = SaveButtonSize.NORMAL,
    val saveButtonPosition: SaveButtonPosition = SaveButtonPosition.RIGHT,
    val saveButtonInlineWithStepper: Boolean = true,
    val saveButtonVerticalPosition: SaveButtonVerticalPosition = SaveButtonVerticalPosition.INLINE,
    val actionButtonColor: ActionButtonColor = ActionButtonColor.GREEN,
    val applyButtonColorToStepper: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val beepSoundProfile: BeepSoundProfile = BeepSoundProfile.BIP_CAIXA,
    val hardwareScannerBeepMode: HardwareScannerBeepMode = HardwareScannerBeepMode.READER_ONLY,
    val appPinEnabled: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val firebaseRoomSlug: String = "",
)
