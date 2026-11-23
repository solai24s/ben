package com.example.ben.data.passwords

import java.net.URI
import java.util.Locale

/**
 * Reads passwords exported from another browser or password manager as CSV (owner, v1.88):
 * Google Password Manager / Chrome / Edge / Brave / Opera ("name,url,username,password,note"),
 * Firefox ("url","username","password","httpRealm",…), Safari ("Title,URL,Username,Password,…"),
 * Bitwarden ("login_uri,login_username,login_password"), 1Password, KeePass and similar.
 * Columns are found by their header names, in any order.
 */
object PasswordImport {
    data class Parsed(
        val logins: List<ImportedLogin>,
        /** Rows that couldn't be used (no web address, an Android app entry, or no password). */
        val skipped: Int,
    )

    class NotAPasswordFile : Exception()

    private val URL_COLUMNS = listOf("url", "login_uri", "website", "web site", "login url", "uri", "origin", "hostname")
    private val USER_COLUMNS = listOf("username", "login_username", "user name", "login", "user", "email", "e-mail")
    private val PASSWORD_COLUMNS = listOf("password", "login_password", "pass")

    fun parse(text: String): Parsed {
        val rows = csvRows(text.removePrefix("﻿"))
        val header = rows.firstOrNull()?.map { it.trim().lowercase(Locale.ROOT) } ?: throw NotAPasswordFile()
        fun column(names: List<String>) = names.firstNotNullOfOrNull { name -> header.indexOf(name).takeIf { it >= 0 } }
        val urlCol = column(URL_COLUMNS) ?: throw NotAPasswordFile()
        val passCol = column(PASSWORD_COLUMNS) ?: throw NotAPasswordFile()
        val userCol = column(USER_COLUMNS)

        val logins = mutableListOf<ImportedLogin>()
        var skipped = 0
        for (row in rows.drop(1)) {
            if (row.all { it.isBlank() }) continue
            val origin = originOf(row.getOrNull(urlCol).orEmpty())
            val password = row.getOrNull(passCol).orEmpty()
            if (origin == null || password.isEmpty()) {
                skipped++
                continue
            }
            logins += ImportedLogin(origin, userCol?.let { row.getOrNull(it) }.orEmpty(), password)
        }
        return Parsed(logins.distinct(), skipped)
    }

    /** "https://github.com/login?x" → "https://github.com"; "github.com" → "https://github.com". */
    internal fun originOf(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val withScheme = if ("://" in text) text else "https://$text"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        // Android app logins ("android://…@com.example.app/") aren't websites.
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return null
        val port = uri.port.takeIf { it != -1 && it != (if (scheme == "https") 443 else 80) }
        return "$scheme://$host" + (port?.let { ":$it" } ?: "")
    }

    /** RFC 4180 CSV: quoted fields may hold commas, line breaks and doubled quotes (""). */
    internal fun csvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                when {
                    c == '"' && text.getOrNull(i + 1) == '"' -> {
                        field.append('"')
                        i++
                    }
                    c == '"' -> quoted = false
                    else -> field.append(c)
                }
            } else {
                when (c) {
                    '"' -> quoted = true
                    ',' -> {
                        row += field.toString()
                        field.clear()
                    }
                    '\r' -> Unit
                    '\n' -> {
                        row += field.toString()
                        field.clear()
                        rows += row
                        row = mutableListOf()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row
        }
        return rows
    }
}
