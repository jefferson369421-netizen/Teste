package com.example.core.utils

import java.security.MessageDigest

/**
 * Utilitário criptográfico leve para armazenar PIN e senha de dupla etapa como hash SHA-256.
 */
object SecurityHashUtils {
    private const val LOCAL_SALT = "ct_android_salt_v1_"

    fun sha256(raw: String): String {
        val bytes = MessageDigest
            .getInstance("SHA-256")
            .digest((LOCAL_SALT + raw.trim()).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
