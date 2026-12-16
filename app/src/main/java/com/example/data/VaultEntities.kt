package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_profiles")
data class VaultProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val iconKey: String, // "gaming", "video", "kids", "work", "guest"
    val allowedPackagesCsv: String,
    val defaultDurationMinutes: Int = 60,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun allowedPackageSet(): Set<String> {
        if (allowedPackagesCsv.isBlank()) return emptySet()
        return allowedPackagesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }
}

object SecurityEventType {
    const val ACTIVATED = "ACTIVATED"
    const val DEACTIVATED = "DEACTIVATED"
    const val AUTO_EXPIRED = "AUTO_EXPIRED"
    const val BLOCKED_APP = "BLOCKED_APP"
    const val AUTH_FAILED = "AUTH_FAILED"
}

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val eventType: String,
    val title: String,
    val detail: String,
    val packageName: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
