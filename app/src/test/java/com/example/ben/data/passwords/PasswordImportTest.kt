package com.example.ben.data.passwords

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordImportTest {

    @Test
    fun googlePasswordManagerAndChrome() {
        val csv = "name,url,username,password,note\r\n" +
            "github.com,https://github.com/login,alice,Secret123,\r\n" +
            "app,android://abc@com.example.app/,bob,pw,\r\n" +
            "nopass,https://example.com/,carol,,\r\n"
        val parsed = PasswordImport.parse(csv)
        assertEquals(listOf(ImportedLogin("https://github.com", "alice", "Secret123")), parsed.logins)
        assertEquals(2, parsed.skipped) // the Android app entry and the one without a password
    }

    @Test
    fun firefoxWithQuotesCommasAndBom() {
        val csv = "﻿\"url\",\"username\",\"password\",\"httpRealm\",\"formActionOrigin\",\"guid\"\n" +
            "\"https://accounts.example.com:8443\",\"a,b\",\"p\"\"q\nr\",\"\",\"https://accounts.example.com\",\"{1}\"\n"
        val parsed = PasswordImport.parse(csv)
        assertEquals(listOf(ImportedLogin("https://accounts.example.com:8443", "a,b", "p\"q\nr")), parsed.logins)
    }

    @Test
    fun safariAndBitwardenColumnsInAnyOrder() {
        val safari = "Title,URL,Username,Password,Notes,OTPAuth\nGitHub,https://GitHub.com/,me,pw1,,\n"
        assertEquals(listOf(ImportedLogin("https://github.com", "me", "pw1")), PasswordImport.parse(safari).logins)

        val bitwarden = "folder,favorite,type,name,notes,fields,reprompt,login_uri,login_username,login_password,login_totp\n" +
            ",,login,Site,,,0,example.org,u,pw2,\n"
        assertEquals(listOf(ImportedLogin("https://example.org", "u", "pw2")), PasswordImport.parse(bitwarden).logins)
    }

    @Test(expected = PasswordImport.NotAPasswordFile::class)
    fun rejectsOtherCsvFiles() {
        PasswordImport.parse("date,amount\n2026-01-01,5\n")
    }

    @Test
    fun origins() {
        assertEquals("https://example.com", PasswordImport.originOf("https://example.com:443/a?b"))
        assertEquals("http://example.com:8080", PasswordImport.originOf("http://example.com:8080/"))
        assertNull(PasswordImport.originOf("ftp://example.com"))
        assertNull(PasswordImport.originOf(""))
    }
}
