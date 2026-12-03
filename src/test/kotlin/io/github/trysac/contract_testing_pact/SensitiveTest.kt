package io.github.trysac.contract_testing_pact

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// Every value below is an inert sample, never used as a credential.
class SensitiveTest {
    @Test
    fun detectsEmailsOutsideReservedDomains() {
        assertEquals("real-looking e-mail address", Sensitive.detect("jane.doe@corp-mail.io"))
        assertNull(Sensitive.detect("jane@example.com"))
        assertNull(Sensitive.detect("jane@mail.example.org"))
        assertNull(Sensitive.detect("jane@host.test"))
        assertNull(Sensitive.detect("jane@host.invalid"))
        assertNull(Sensitive.detect("jane@dev.localhost"))
        assertNull(Sensitive.detect("jane@localhost"))
    }

    @Test
    fun detectsTokensAndKeys() {
        val jwt = "eyJ" + "hbGciOiJIUzI1NiJ9" + "." + "eyJ" + "zdWIiOiIxMjM0" + "." + "c2lnbmF0dXJl"
        assertEquals("JSON Web Token", Sensitive.detect(jwt))
        assertEquals("cloud access key id", Sensitive.detect("AKIA" + "IOSFODNN7EXAMPLE"))
        assertNull(Sensitive.detect("AKIA" + "IOSFODNN7EXAMPLE0"))
    }

    @Test
    fun detectsCardsWithLuhn() {
        assertEquals("payment card number", Sensitive.detect("4111 1111 1111 1111"))
        assertEquals("payment card number", Sensitive.detect("4111111111111111"))
        assertNull(Sensitive.detect("4111111111111112"))
        assertNull(Sensitive.detect("1700000000000"))
        assertNull(Sensitive.detect("1111111111111117"))
    }

    @Test
    fun detectsNationalIds() {
        assertEquals("national id number", Sensitive.detect("id 123-45-6789"))
        assertNull(Sensitive.detect("9123-45-67890"))
    }

    @Test
    fun detectsSecretLikeValuesByKey() {
        assertEquals("secret-like value", Sensitive.byKey("password", "hunter2hunter2hunter2"))
        assertNull(Sensitive.byKey("password", "abc"))
        assertNull(Sensitive.byKey("password", "onlylettersonlyletters"))
        assertNull(Sensitive.byKey("name", "hunter2hunter2hunter2"))
    }
}
