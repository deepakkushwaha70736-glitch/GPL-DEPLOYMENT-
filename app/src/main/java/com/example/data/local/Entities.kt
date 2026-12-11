package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey
    val recordKey: String,
    val location: String,
    val slNo: Int,
    val pdfPage: String,
    val setNumbers: String,
    val aniNumbers: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val query: String,
    val mode: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey
    val username: String, // lowercase normalized login ID
    val displayName: String,
    val role: String, // "ADMIN" or "OFFICER"
    val passwordSalt: String,
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "gpl_overrides")
data class GplOverrideEntity(
    @PrimaryKey
    val recordId: String,
    val slNo: Int,
    val pdfPage: String,
    val location: String?,
    val stMobSetNX3720: String?,
    val zeroDbGp: String?,
    val threeDbGp: String?,
    val zeroDbMagnetic: String?,
    val whipAntenna: String?,
    val powerSupply: String?,
    val battery12V: String?,
    val tMast: String?,
    val giPole: String?,
    val pneumaticMast: String?,
    val hhSetNX3220: String?,
    val suBattsCharger: String?,
    val paSystem: String?,
    val remarks: String?,
    val equipmentCodesJson: String, // JSON array of strings
    val aniRecordsJson: String, // JSON array of objects
    val distanceFromDcr: String?,
    val antennaHeightFeet: String?,
    val isCustomRecord: Boolean = false,
    val updatedBy: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "set_transfers")
data class SetTransferEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val setCode: String,
    val aniNumber: String?,
    val fromRecordId: String,
    val fromLocation: String,
    val toRecordId: String,
    val toLocation: String,
    val reason: String,
    val transferredBy: String,
    val timestamp: Long = System.currentTimeMillis()
)
