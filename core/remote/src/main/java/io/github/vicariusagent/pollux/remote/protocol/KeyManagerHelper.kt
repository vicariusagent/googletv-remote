package io.github.vicariusagent.pollux.remote.protocol

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import java.math.BigInteger
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.util.Date
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import javax.security.auth.x500.X500Principal

/**
 * Pollux client identity and TV certificate pinning.
 *
 * The private key is generated and retained by Android Keystore. It is never exported to a
 * PKCS#12 file or copied into app storage. During first pairing, the TV's self-signed
 * certificate is accepted only long enough for the on-screen PIN proof; after successful
 * pairing its SHA-256 fingerprint is pinned per host.
 */
object KeyManagerHelper {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "pollux_android_tv_remote_client"
    private const val PREFS = "pollux_tv_pairings"
    private const val PAIRED_PREFIX = "paired_"
    private const val FINGERPRINT_PREFIX = "server_sha256_"

    fun isHostPaired(context: Context, host: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getBoolean(PAIRED_PREFIX + hostKey(host), false) &&
            !prefs.getString(FINGERPRINT_PREFIX + hostKey(host), null).isNullOrBlank()
    }

    fun setHostPaired(context: Context, host: String, paired: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit().putBoolean(PAIRED_PREFIX + hostKey(host), paired)
        if (!paired) editor.remove(FINGERPRINT_PREFIX + hostKey(host))
        editor.apply()
    }

    fun pinServerCertificate(context: Context, host: String, certificate: X509Certificate) {
        val fingerprint = MessageDigest.getInstance("SHA-256")
            .digest(certificate.encoded)
            .joinToString("") { "%02x".format(it) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(FINGERPRINT_PREFIX + hostKey(host), fingerprint)
            .apply()
    }

    fun getOrCreateSslContext(
        context: Context,
        clientName: String = "Pollux",
        host: String
    ): SSLContext {
        ensureClientIdentity(context, clientName)
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, null)
        }
        val expectedFingerprint = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(FINGERPRINT_PREFIX + hostKey(host), null)

        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                if (expectedFingerprint.isNullOrBlank()) return
                val leaf = chain?.firstOrNull()
                    ?: throw CertificateException("TV did not present a certificate")
                val actual = MessageDigest.getInstance("SHA-256")
                    .digest(leaf.encoded)
                    .joinToString("") { "%02x".format(it) }
                if (!MessageDigest.isEqual(
                        expectedFingerprint.toByteArray(Charsets.US_ASCII),
                        actual.toByteArray(Charsets.US_ASCII)
                    )
                ) {
                    throw CertificateException("The TV certificate changed. Re-pair this device to continue.")
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }

        return SSLContext.getInstance("TLSv1.2").apply {
            init(keyManagers.keyManagers, arrayOf<TrustManager>(trustManager), SecureRandom())
        }
    }

    fun getClientCertificate(context: Context): X509Certificate {
        ensureClientIdentity(context, "Pollux")
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        return keyStore.getCertificate(KEY_ALIAS) as? X509Certificate
            ?: throw IllegalStateException("Pollux client certificate is unavailable")
    }

    private fun ensureClientIdentity(context: Context, clientName: String) {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            val existingKey = keyStore.getKey(KEY_ALIAS, null) as? PrivateKey
            val tlsCompatible = existingKey?.let { privateKey ->
                runCatching {
                    val info = KeyFactory.getInstance(privateKey.algorithm, KEYSTORE_PROVIDER)
                        .getKeySpec(privateKey, KeyInfo::class.java)
                    val requiredPurposes = KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_ENCRYPT
                    info.purposes and requiredPurposes == requiredPurposes &&
                        info.encryptionPaddings.contains(KeyProperties.ENCRYPTION_PADDING_NONE)
                }.getOrDefault(false)
            } ?: false

            if (tlsCompatible) return

            // Older Pollux builds created a sign-only key. Conscrypt needs raw RSA
            // (RSA/ECB/NoPadding) for TLS client authentication, so rotate that key.
            // The TV has the old public key paired; remove those records so the user
            // is prompted to pair again with the new client identity.
            keyStore.deleteEntry(KEY_ALIAS)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        }

        val now = System.currentTimeMillis()
        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, KEYSTORE_PROVIDER)
        generator.initialize(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_ENCRYPT
            )
                .setKeySize(2048)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                // Conscrypt may perform the RSA client-auth operation through a raw
                // RSA cipher; explicitly permit NoPadding on the Keystore key.
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE,
                    KeyProperties.ENCRYPTION_PADDING_RSA_PKCS1
                )
                .setCertificateSubject(X500Principal("CN=$clientName"))
                .setCertificateSerialNumber(BigInteger.valueOf(now.coerceAtLeast(1L)))
                .setCertificateNotBefore(Date(now - 86_400_000L))
                .setCertificateNotAfter(Date(now + 10L * 365L * 86_400_000L))
                .setUserAuthenticationRequired(false)
                .build()
        )
        generator.generateKeyPair()
    }

    fun computePairingSecret(
        clientCert: X509Certificate,
        serverCert: X509Certificate,
        pinCode: String
    ): ByteArray {
        val pin = pinCode.trim().uppercase()
        require(pin.matches(Regex("[0-9A-F]{6}"))) { "PIN must be six hexadecimal characters" }
        val clientPublicKey = clientCert.publicKey as? RSAPublicKey
            ?: throw IllegalArgumentException("Pollux client certificate is not RSA")
        val serverPublicKey = serverCert.publicKey as? RSAPublicKey
            ?: throw IllegalArgumentException("TV certificate is not RSA")

        val digest = MessageDigest.getInstance("SHA-256")
        // BigInteger.toByteArray() gives the positive, big-endian representation including
        // the sign-protection zero byte required when the most-significant bit is set.
        digest.update(clientPublicKey.modulus.toByteArray())
        digest.update(clientPublicKey.publicExponent.toByteArray())
        digest.update(serverPublicKey.modulus.toByteArray())
        digest.update(serverPublicKey.publicExponent.toByteArray())
        digest.update(hexToBytes(pin.substring(2)))

        val secret = digest.digest()
        val expectedCheckByte = pin.substring(0, 2).toInt(16)
        val actualCheckByte = secret[0].toInt() and 0xff
        require(expectedCheckByte == actualCheckByte) { "PIN verification failed" }
        return secret
    }

    private fun hexToBytes(value: String): ByteArray {
        require(value.length % 2 == 0)
        return ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    private fun hostKey(host: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(host.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
