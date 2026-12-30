package io.github.haku64.dsbalance.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreCipherTest {

    private val cipher = AndroidKeyStoreCipher()

    @Test
    fun encryptThenDecrypt_roundTrips() {
        val id = UUID.randomUUID().toString()
        val plain = "sk-test-1234567890abcdef"
        val secret = cipher.encrypt(plain, id)

        assertNotEquals(plain, secret.cipherText)
        assertEquals(plain, cipher.decrypt(secret.cipherText, secret.iv, id))
    }

    @Test
    fun encrypt_samePlainText_producesDifferentCipherTextAndIv() {
        val first = cipher.encrypt("sk-test", "record-a")
        val second = cipher.encrypt("sk-test", "record-a")

        assertNotEquals(first.cipherText, second.cipherText)
        assertNotEquals(first.iv, second.iv)
    }

    @Test
    fun decrypt_withWrongAssociatedData_fails() {
        val secret = cipher.encrypt("sk-test", "record-a")

        assertThrows(Exception::class.java) {
            cipher.decrypt(secret.cipherText, secret.iv, "record-b")
        }
    }
}
