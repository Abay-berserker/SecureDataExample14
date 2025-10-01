package com.example.securedataexample

import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class MainActivity : AppCompatActivity() {

    private lateinit var authResultTextView: TextView
    private lateinit var encryptionResultTextView: TextView
    private lateinit var decryptionResultTextView: TextView
    private lateinit var editTextData: EditText

    private val keyStore: KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private val keyAlias = "MySecretKey"
    private var encryptedData: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initializeViews()
        setupClickListeners()
        initializeKeyStore() // ← ТЕПЕРЬ ЭТОТ МЕТОД ЕСТЬ!

        enableEncryptionButtons(true)
        authResultTextView.text = "Статус: Готов к работе"
    }

    private fun initializeViews() {
        authResultTextView = findViewById(R.id.authResultTextView)
        encryptionResultTextView = findViewById(R.id.encryptionResultTextView)
        decryptionResultTextView = findViewById(R.id.decryptionResultTextView)
        editTextData = findViewById(R.id.editTextData)
    }

    private fun setupClickListeners() {
        findViewById<Button>(R.id.biometricAuthButton).setOnClickListener {
            Toast.makeText(this, "Аутентификация временно отключена", Toast.LENGTH_SHORT).show()
            authResultTextView.text = "Статус: Аутентификация пропущена"
            enableEncryptionButtons(true)
        }

        findViewById<Button>(R.id.buttonEncrypt).setOnClickListener {
            encryptData()
        }

        findViewById<Button>(R.id.buttonDecrypt).setOnClickListener {
            decryptData()
        }
    }

    // ← ВОТ ОН, ПРОПАВШИЙ МЕТОД!
    private fun initializeKeyStore() {
        try {
            if (!keyStore.containsAlias(keyAlias)) {
                createKey()
                Toast.makeText(this, "Ключ успешно создан", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Ключ уже существует", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка инициализации Keystore: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createKey() {
        try {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
            keyGenerator.init(keyGenParameterSpec)
            keyGenerator.generateKey()
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка создания ключа: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getSecretKey(): SecretKey {
        return keyStore.getKey(keyAlias, null) as SecretKey
    }

    private fun enableEncryptionButtons(enabled: Boolean) {
        findViewById<Button>(R.id.buttonEncrypt).isEnabled = enabled
        findViewById<Button>(R.id.buttonDecrypt).isEnabled = enabled
    }

    private fun encryptData() {
        val plainText = editTextData.text.toString().trim()
        if (plainText.isEmpty()) {
            Toast.makeText(this, "Введите текст для шифрования", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
            val iv = cipher.iv
            val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

            encryptedData = iv + cipherText

            encryptionResultTextView.text = "Данные зашифрованы (${encryptedData!!.size} байт)"
            decryptionResultTextView.text = "Результат расшифровки: -"

            Toast.makeText(this, "Данные успешно зашифрованы", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка шифрования: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun decryptData() {
        if (encryptedData == null) {
            Toast.makeText(this, "Сначала зашифруйте данные", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = encryptedData!!.copyOfRange(0, 12)
            val cipherText = encryptedData!!.copyOfRange(12, encryptedData!!.size)

            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), GCMParameterSpec(128, iv))
            val plainText = cipher.doFinal(cipherText)

            val decryptedText = String(plainText, Charsets.UTF_8)
            decryptionResultTextView.text = "Результат расшифровки: $decryptedText"

            Toast.makeText(this, "Данные успешно расшифрованы", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка расшифровки: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}