package com.example.ui.routes

import kotlinx.serialization.Serializable

/**
 * Rotas type-safe do Navigation Compose para todas as telas do sistema.
 */
@Serializable
sealed interface AppRoute {
    @Serializable data object Splash : AppRoute
    @Serializable data object PinLock : AppRoute
    @Serializable data object Onboarding : AppRoute
    @Serializable data object Dashboard : AppRoute
    @Serializable data object Conference : AppRoute
    @Serializable data object ImportItems : AppRoute
    @Serializable data object History : AppRoute
    @Serializable data class TransferReadOnly(val transferId: String) : AppRoute
    @Serializable data object Reports : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object SoundSettings : AppRoute
    @Serializable data object AuditLogs : AppRoute
    @Serializable data object About : AppRoute
}
