package com.example.ben.data.passwords

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * One saved login. [username] and [password] are encrypted ([PasswordCrypto]); the site isn't
 * (Ben needs it to find a page's logins). [host] is [origin]'s host in lower case.
 */
@Entity(tableName = "logins", indices = [Index("host")])
data class LoginEntity(
    @PrimaryKey val guid: String,
    val origin: String,
    val host: String,
    @ColumnInfo(name = "form_action_origin") val formActionOrigin: String?,
    @ColumnInfo(name = "http_realm") val httpRealm: String?,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val username: ByteArray,
    @ColumnInfo(typeAffinity = ColumnInfo.BLOB) val password: ByteArray,
    @ColumnInfo(name = "time_created") val timeCreated: Long,
    @ColumnInfo(name = "time_last_used") val timeLastUsed: Long,
    @ColumnInfo(name = "time_password_changed") val timePasswordChanged: Long,
) {
    // ByteArray fields: compare by guid (Room never needs value equality here).
    override fun equals(other: Any?) = other is LoginEntity && other.guid == guid
    override fun hashCode() = guid.hashCode()
}

/** A site the user said "Never" to: Ben doesn't offer to save passwords there. */
@Entity(tableName = "never_save")
data class NeverSaveEntity(@PrimaryKey val host: String)

@Dao
interface PasswordDao {
    @Query("SELECT * FROM logins ORDER BY host, time_created")
    fun all(): Flow<List<LoginEntity>>

    @Query("SELECT * FROM logins")
    suspend fun allOnce(): List<LoginEntity>

    /** Logins for [domain] or any of its subdomains (what the engine asks for). */
    @Query("SELECT * FROM logins WHERE host = :domain OR host LIKE '%.' || :domain")
    suspend fun forDomain(domain: String): List<LoginEntity>

    @Query("SELECT * FROM logins WHERE origin = :origin")
    suspend fun forOrigin(origin: String): List<LoginEntity>

    @Query("SELECT * FROM logins WHERE guid = :guid")
    suspend fun byGuid(guid: String): LoginEntity?

    @Upsert
    suspend fun upsert(login: LoginEntity)

    @Upsert
    suspend fun upsertAll(logins: List<LoginEntity>)

    @Query("UPDATE logins SET time_last_used = :time WHERE guid = :guid")
    suspend fun markUsed(guid: String, time: Long)

    @Query("DELETE FROM logins WHERE guid = :guid")
    suspend fun delete(guid: String)

    @Query("DELETE FROM logins")
    suspend fun deleteAll()

    @Query("SELECT host FROM never_save ORDER BY host")
    fun neverSave(): Flow<List<String>>

    @Upsert
    suspend fun addNeverSave(site: NeverSaveEntity)

    @Query("DELETE FROM never_save WHERE host = :host")
    suspend fun removeNeverSave(host: String)
}

/**
 * Saved passwords live in their own database file ("passwords.db"), apart from Ben's other data,
 * so it can be kept out of backups and device transfers (res/xml backup rules).
 */
@Database(entities = [LoginEntity::class, NeverSaveEntity::class], version = 1, exportSchema = true)
abstract class PasswordDatabase : RoomDatabase() {
    abstract fun dao(): PasswordDao

    companion object {
        const val FILE = "passwords.db"

        @Volatile
        private var instance: PasswordDatabase? = null

        fun get(context: Context): PasswordDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, PasswordDatabase::class.java, FILE)
                    .build()
                    .also { instance = it }
            }
    }
}
