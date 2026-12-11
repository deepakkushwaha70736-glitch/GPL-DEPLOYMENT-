package com.example.data.repository

import android.content.Context
import com.example.data.local.PoliceDao
import com.example.data.local.UserAccountEntity
import com.example.data.model.LoggedInUser
import com.example.data.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

class AuthRepository(
    context: Context,
    private val dao: PoliceDao
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    val allUsers: Flow<List<UserAccountEntity>> = dao.getAllUsers()

    suspend fun ensureDefaultAccountsSeeded() = withContext(Dispatchers.IO) {
        if (dao.getUserCount() == 0) {
            dao.upsertUser(
                createHashedAccount(
                    username = DEFAULT_ADMIN_USERNAME,
                    displayName = "GPL Admin (Hathras)",
                    role = UserRole.ADMIN,
                    rawPin = DEFAULT_ADMIN_PIN
                )
            )
            dao.upsertUser(
                createHashedAccount(
                    username = DEFAULT_OFFICER_USERNAME,
                    displayName = "Police Officer",
                    role = UserRole.OFFICER,
                    rawPin = DEFAULT_OFFICER_PIN
                )
            )
        }
    }

    suspend fun restoreSavedSession(): LoggedInUser? = withContext(Dispatchers.IO) {
        ensureDefaultAccountsSeeded()
        val savedUsername = prefs.getString(KEY_LOGGED_IN_USER, null)?.trim()?.lowercase(Locale.ROOT)
            ?: return@withContext null
        val entity = dao.getUserByUsername(savedUsername) ?: return@withContext null
        entity.toLoggedInUser()
    }

    suspend fun loginAsOfficer(
        rememberSession: Boolean
    ): Result<LoggedInUser> = withContext(Dispatchers.IO) {
        ensureDefaultAccountsSeeded()
        val officerAccount = dao.getUserByUsername(DEFAULT_OFFICER_USERNAME)
            ?: createHashedAccount(
                username = DEFAULT_OFFICER_USERNAME,
                displayName = "Police Officer",
                role = UserRole.OFFICER,
                rawPin = ""
            ).also { dao.upsertUser(it) }

        if (rememberSession) {
            prefs.edit().putString(KEY_LOGGED_IN_USER, officerAccount.username).apply()
        } else {
            prefs.edit().remove(KEY_LOGGED_IN_USER).apply()
        }

        Result.success(officerAccount.toLoggedInUser())
    }

    suspend fun login(
        usernameInput: String,
        pinInput: String,
        rememberSession: Boolean
    ): Result<LoggedInUser> = withContext(Dispatchers.IO) {
        ensureDefaultAccountsSeeded()
        val normalizedUser = usernameInput.trim().lowercase(Locale.ROOT)
        val trimmedPin = pinInput.trim()

        if (normalizedUser.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("कृपया यूज़रनेम दर्ज करें"))
        }

        val account = dao.getUserByUsername(normalizedUser)
            ?: return@withContext Result.failure(IllegalArgumentException("यह यूज़रनेम पंजीकृत नहीं है"))

        val accountRole = UserRole.fromRaw(account.role)
        if (accountRole == UserRole.ADMIN) {
            if (trimmedPin.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("एडमिन लॉग-इन के लिए पिन / पासवर्ड आवश्यक है"))
            }
            val computedHash = hashPassword(trimmedPin, account.passwordSalt)
            if (!MessageDigest.isEqual(computedHash.toByteArray(), account.passwordHash.toByteArray())) {
                return@withContext Result.failure(IllegalArgumentException("गलत एडमिन पिन / पासवर्ड। कृपया पुनः प्रयास करें"))
            }
        }

        if (rememberSession) {
            prefs.edit().putString(KEY_LOGGED_IN_USER, account.username).apply()
        } else {
            prefs.edit().remove(KEY_LOGGED_IN_USER).apply()
        }

        Result.success(account.toLoggedInUser())
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        prefs.edit().remove(KEY_LOGGED_IN_USER).apply()
    }

    suspend fun changePassword(
        username: String,
        currentPin: String,
        newPin: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val normalized = username.trim().lowercase(Locale.ROOT)
        val account = dao.getUserByUsername(normalized)
            ?: return@withContext Result.failure(IllegalArgumentException("खाता नहीं मिला"))

        val currentHash = hashPassword(currentPin.trim(), account.passwordSalt)
        if (!MessageDigest.isEqual(currentHash.toByteArray(), account.passwordHash.toByteArray())) {
            return@withContext Result.failure(IllegalArgumentException("वर्तमान पिन गलत है"))
        }

        val cleanNew = newPin.trim()
        if (cleanNew.length < 4) {
            return@withContext Result.failure(IllegalArgumentException("नया पिन कम से कम 4 अक्षरों/अंकों का होना चाहिए"))
        }

        val newSalt = generateSalt()
        val newHash = hashPassword(cleanNew, newSalt)
        dao.upsertUser(
            account.copy(
                passwordSalt = newSalt,
                passwordHash = newHash
            )
        )
        Result.success(Unit)
    }

    suspend fun createOrUpdateUserAccount(
        usernameInput: String,
        displayNameInput: String,
        role: UserRole,
        rawPin: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val normalized = usernameInput.trim().lowercase(Locale.ROOT)
        val cleanName = displayNameInput.trim()
        val cleanPin = rawPin.trim()

        if (!normalized.matches(Regex("^[a-z0-9_.-]{3,32}$"))) {
            return@withContext Result.failure(
                IllegalArgumentException("यूज़रनेम 3-32 अक्षरों का (a-z, 0-9, _, .) होना चाहिए")
            )
        }
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("कृपया पूरा नाम दर्ज करें"))
        }
        if (role == UserRole.ADMIN && cleanPin.length < 4) {
            return@withContext Result.failure(IllegalArgumentException("एडमिन पिन कम से कम 4 अंकों/अक्षरों का रखें"))
        }

        dao.upsertUser(
            createHashedAccount(
                username = normalized,
                displayName = cleanName,
                role = role,
                rawPin = if (role == UserRole.ADMIN) cleanPin else ""
            )
        )
        Result.success(Unit)
    }

    suspend fun deleteUserAccount(
        targetUsername: String,
        actingUsername: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val target = targetUsername.trim().lowercase(Locale.ROOT)
        val acting = actingUsername.trim().lowercase(Locale.ROOT)
        if (target == acting) {
            return@withContext Result.failure(IllegalArgumentException("आप अपना स्वयं का लॉग-इन खाता नहीं हटा सकते"))
        }
        if (target == DEFAULT_ADMIN_USERNAME) {
            return@withContext Result.failure(IllegalArgumentException("मुख्य एडमिन खाता हटाया नहीं जा सकता"))
        }
        dao.deleteUser(target)
        Result.success(Unit)
    }

    private fun createHashedAccount(
        username: String,
        displayName: String,
        role: UserRole,
        rawPin: String
    ): UserAccountEntity {
        val salt = generateSalt()
        val hash = hashPassword(rawPin, salt)
        return UserAccountEntity(
            username = username.lowercase(Locale.ROOT),
            displayName = displayName,
            role = role.name,
            passwordSalt = salt,
            passwordHash = hash
        )
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin:hathras_gpl_v1".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun UserAccountEntity.toLoggedInUser(): LoggedInUser {
        return LoggedInUser(
            username = username,
            displayName = displayName,
            role = UserRole.fromRaw(role)
        )
    }

    companion object {
        private const val PREFS_NAME = "hathras_police_auth_prefs"
        private const val KEY_LOGGED_IN_USER = "logged_in_username"
        const val DEFAULT_ADMIN_USERNAME = "admin"
        const val DEFAULT_ADMIN_PIN = "1234"
        const val DEFAULT_OFFICER_USERNAME = "officer"
        const val DEFAULT_OFFICER_PIN = "0000"
    }
}
