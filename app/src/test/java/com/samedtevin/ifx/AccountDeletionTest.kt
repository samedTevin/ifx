package com.samedtevin.ifx

import com.samedtevin.ifx.auth.AccountDeletion
import com.samedtevin.ifx.auth.FirebaseAuthService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountDeletionTest {
    @Test
    fun accountThatTheServerKeeps_isNotCalledDeleted() {
        mapOf(
            "ERROR_REQUIRES_RECENT_LOGIN" to AccountDeletion.SIGN_IN_AGAIN,
            "ERROR_USER_TOKEN_EXPIRED" to AccountDeletion.SIGN_IN_AGAIN,
            "ERROR_USER_NOT_FOUND" to AccountDeletion.DELETED,
            "ERROR_INTERNAL_ERROR" to AccountDeletion.FAILED,
            null to AccountDeletion.FAILED
        ).forEach { (code, expected) -> assertEquals(code, expected, FirebaseAuthService.deletionAfter(code)) }
    }

    @Test
    fun userIsAskedInTheWayTheySignedIn() {
        assertTrue(FirebaseAuthService.asksForPassword(listOf("password"), isGoogle = false))
        assertTrue(FirebaseAuthService.asksForPassword(listOf("google.com", "password"), isGoogle = false))
        assertFalse(FirebaseAuthService.asksForPassword(listOf("google.com", "password"), isGoogle = true))
        assertFalse(FirebaseAuthService.asksForPassword(listOf("google.com"), isGoogle = false))
    }
}
