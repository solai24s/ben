package com.example.ben.data.passwords

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.GeckoResult
import java.util.Locale
import java.util.UUID

/** A saved login, decrypted (only ever in memory). */
data class SavedLogin(
    val guid: String,
    val origin: String,
    val host: String,
    val formActionOrigin: String?,
    val httpRealm: String?,
    val username: String,
    val password: String,
    val timeCreated: Long,
    val timeLastUsed: Long,
    val timePasswordChanged: Long,
) {
    fun toEntry(): Autocomplete.LoginEntry = Autocomplete.LoginEntry.Builder()
        .guid(guid)
        .origin(origin)
        .formActionOrigin(formActionOrigin)
        .httpRealm(httpRealm)
        .username(username)
        .password(password)
        .build()

    // Never print a password (e.g. in a log or a crash message).
    override fun toString() = "SavedLogin(guid=$guid, origin=$origin)"
}

/**
 * Ben's password manager (owner, v1.86): saved logins, encrypted on this phone only.
 * The engine finds login forms, asks here for a site's logins ([storageDelegate]), and hands
 * over logins the user chose to save. Nothing here ever goes over the network.
 */
class PasswordStore private constructor(context: Context) {
    private val dao = PasswordDatabase.get(context).dao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Sites the user said "Never" to (lower-case hosts). */
    val neverSave: StateFlow<Set<String>> = dao.neverSave()
        .map { it.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** Every saved login, decrypted, sorted by site (for App Settings; only collect while unlocked). */
    fun all(): Flow<List<SavedLogin>> = dao.all().map { list -> list.mapNotNull(::decryptOrNull) }

    /** How many logins are saved (no decrypting). */
    val count: StateFlow<Int> = dao.all().map { it.size }.stateIn(scope, SharingStarted.Eagerly, 0)

    fun isNeverSave(host: String?) = host != null && host.lowercase(Locale.ROOT) in neverSave.value

    fun addNeverSave(host: String) {
        scope.launch { dao.addNeverSave(NeverSaveEntity(host.lowercase(Locale.ROOT))) }
    }

    fun removeNeverSave(host: String) {
        scope.launch { dao.removeNeverSave(host) }
    }

    suspend fun delete(guid: String) = dao.delete(guid)

    suspend fun deleteAll() = dao.deleteAll()

    /** Logins for [domain] and its subdomains. */
    suspend fun forDomain(domain: String): List<SavedLogin> {
        val d = domain.lowercase(Locale.ROOT)
        return dao.forDomain(d)
            .filter { it.host == d || it.host.endsWith(".$d") }
            .mapNotNull(::decryptOrNull)
    }

    /** True if [entry] would replace a saved login (same guid, or same site and username). */
    suspend fun isUpdate(entry: Autocomplete.LoginEntry): Boolean = existingFor(entry) != null

    /** Saves [entry] (new or changed). A login for the same site and username is updated, not doubled. */
    suspend fun save(entry: Autocomplete.LoginEntry) {
        val origin = entry.origin.takeIf { it.isNotBlank() } ?: return
        val host = hostOf(origin) ?: return
        val now = System.currentTimeMillis()
        val old = existingFor(entry)
        val password = entry.password.orEmpty()
        dao.upsert(
            LoginEntity(
                guid = old?.guid ?: UUID.randomUUID().toString(),
                origin = origin,
                host = host,
                formActionOrigin = entry.formActionOrigin ?: old?.formActionOrigin,
                httpRealm = entry.httpRealm ?: old?.httpRealm,
                username = PasswordCrypto.encrypt(entry.username.orEmpty()),
                password = PasswordCrypto.encrypt(password),
                timeCreated = old?.timeCreated ?: now,
                timeLastUsed = now,
                timePasswordChanged = if (old == null || old.password != password) now else old.timePasswordChanged,
            ),
        )
    }

    /**
     * Adds logins read from a file ([PasswordImport]). Ones already saved (same site, username
     * and password) are skipped; same site and username with a different password are updated.
     * Returns how many were added or updated.
     */
    suspend fun import(logins: List<ImportedLogin>): Int {
        val existing = dao.allOnce().mapNotNull(::decryptOrNull)
            .associateBy { it.origin to it.username }
            .toMutableMap()
        val now = System.currentTimeMillis()
        val changed = mutableListOf<LoginEntity>()
        for (login in logins) {
            val host = hostOf(login.origin) ?: continue
            val old = existing[login.origin to login.username]
            if (old != null && old.password == login.password) continue
            val entity = LoginEntity(
                guid = old?.guid ?: UUID.randomUUID().toString(),
                origin = login.origin,
                host = host,
                formActionOrigin = old?.formActionOrigin,
                httpRealm = old?.httpRealm,
                username = PasswordCrypto.encrypt(login.username),
                password = PasswordCrypto.encrypt(login.password),
                timeCreated = old?.timeCreated ?: now,
                timeLastUsed = old?.timeLastUsed ?: now,
                timePasswordChanged = now,
            )
            changed += entity
            existing[login.origin to login.username] = decryptOrNull(entity) ?: continue
        }
        dao.upsertAll(changed)
        return changed.size
    }

    private suspend fun existingFor(entry: Autocomplete.LoginEntry): SavedLogin? {
        entry.guid?.let { guid -> dao.byGuid(guid)?.let { return decryptOrNull(it) } }
        val origin = entry.origin ?: return null
        val username = entry.username.orEmpty()
        return dao.forOrigin(origin).mapNotNull(::decryptOrNull).firstOrNull { it.username == username }
    }

    private fun decryptOrNull(e: LoginEntity): SavedLogin? = try {
        SavedLogin(
            guid = e.guid,
            origin = e.origin,
            host = e.host,
            formActionOrigin = e.formActionOrigin,
            httpRealm = e.httpRealm,
            username = PasswordCrypto.decrypt(e.username),
            password = PasswordCrypto.decrypt(e.password),
            timeCreated = e.timeCreated,
            timeLastUsed = e.timeLastUsed,
            timePasswordChanged = e.timePasswordChanged,
        )
    } catch (t: Exception) {
        // The key is gone (e.g. data copied from another phone) or the row was tampered with.
        Log.w(TAG, "Couldn't decrypt a saved login for ${e.host}: ${t.javaClass.simpleName}")
        null
    }

    /**
     * What the engine calls: it asks for a site's logins when a page has a login form, saves
     * the ones the user agreed to save, and reports when one was used to fill a form.
     * [enabled] is the "Save and fill passwords" switch.
     */
    fun storageDelegate(enabled: () -> Boolean) = object : Autocomplete.StorageDelegate {
        override fun onLoginFetch(domain: String): GeckoResult<Array<Autocomplete.LoginEntry>>? {
            if (!enabled()) return GeckoResult.fromValue(emptyArray())
            return resultOf { forDomain(domain).map { it.toEntry() }.toTypedArray() }
        }

        // Every login at once (the engine uses it rarely, e.g. for related sites): same rule.
        override fun onLoginFetch(): GeckoResult<Array<Autocomplete.LoginEntry>>? {
            if (!enabled()) return GeckoResult.fromValue(emptyArray())
            return resultOf { dao.allOnce().mapNotNull(::decryptOrNull).map { it.toEntry() }.toTypedArray() }
        }

        override fun onLoginSave(login: Autocomplete.LoginEntry) {
            if (!enabled()) return
            scope.launch { save(login) }
        }

        override fun onLoginUsed(login: Autocomplete.LoginEntry, usedFields: Int) {
            val guid = login.guid ?: return
            scope.launch { dao.markUsed(guid, System.currentTimeMillis()) }
        }
    }

    private fun <T> resultOf(block: suspend () -> T): GeckoResult<T> {
        val result = GeckoResult<T>()
        scope.launch {
            try {
                result.complete(block())
            } catch (t: Exception) {
                result.completeExceptionally(t)
            }
        }
        return result
    }

    /** Runs [block] on the store's background thread (for screens). */
    suspend fun <T> io(block: suspend PasswordStore.() -> T): T = withContext(Dispatchers.IO) { block() }

    companion object {
        private const val TAG = "Passwords"

        /** "https://Accounts.Example.com:443" → "accounts.example.com"; null if it isn't a web address. */
        fun hostOf(origin: String): String? {
            val uri = runCatching { Uri.parse(origin) }.getOrNull() ?: return null
            if (uri.scheme != "https" && uri.scheme != "http") return null
            return uri.host?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        }

        @Volatile
        private var instance: PasswordStore? = null

        fun get(context: Context): PasswordStore =
            instance ?: synchronized(this) {
                instance ?: PasswordStore(context.applicationContext).also { instance = it }
            }
    }
}

/** A login read from an exported file, before it's saved. [origin] is "https://host[:port]". */
data class ImportedLogin(val origin: String, val username: String, val password: String) {
    override fun toString() = "ImportedLogin(origin=$origin)"
}
