package ru.ytkab0bp.slicebeam.iroh

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.MessageDigest
import android.util.Base64

/**
 * Handles the "Add Printer" and "Uninstall Module" workflows natively via USB OTG.
 */
class IrohProvisioningManager(private val context: Context, private val printerDao: PrinterDao) {

    // Phase A: Binary Retrieval
    suspend fun downloadIrohBinary(
        downloadUrl: String = "https://github.com/n0-computer/iroh/releases/latest/download/iroh-armv7-unknown-linux-gnueabihf",
        expectedHash: String = "" // In production, this should be the known SHA-256 hash of the binary
    ): File? {
        return withContext(Dispatchers.IO) {
            try {
                val cacheFile = File(context.cacheDir, "iroh_armv7")

                // If it exists and we have an expected hash, verify it before returning
                if (cacheFile.exists()) {
                    if (expectedHash.isNotEmpty() && verifyFileHash(cacheFile, expectedHash)) {
                        return@withContext cacheFile
                    } else if (expectedHash.isEmpty()) {
                        // For demonstration without a hardcoded hash, just return the cached file
                        return@withContext cacheFile
                    } else {
                        // Hash mismatch on existing file, delete and re-download
                        cacheFile.delete()
                    }
                }

                val url = URL(downloadUrl)
                val connection = url.openConnection()
                connection.connect()

                val input = connection.getInputStream()
                val output = FileOutputStream(cacheFile)

                input.use { i -> output.use { o -> i.copyTo(o) } }

                // Verify hash after download
                if (expectedHash.isNotEmpty() && !verifyFileHash(cacheFile, expectedHash)) {
                    cacheFile.delete()
                    throw Exception("Cryptographic hash verification failed for downloaded binary")
                }

                cacheFile
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun verifyFileHash(file: File, expectedHash: String): Boolean {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { fis ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                md.update(buffer, 0, bytesRead)
            }
        }
        val hashBytes = md.digest()
        val hashString = hashBytes.joinToString("") { "%02x".format(it) }
        return hashString.equals(expectedHash, ignoreCase = true)
    }

    // Phase B: Keypair Generation
    fun generatePrinterIdentity(): KeyPair {
        val keyGen = KeyPairGenerator.getInstance("Ed25519")
        keyGen.initialize(256, SecureRandom())
        return keyGen.generateKeyPair()
    }

    // Phase C & "Add Printer" Workflow
    suspend fun deployToUsbDrive(usbRootUri: Uri, mode: String, printerName: String) {
        withContext(Dispatchers.IO) {
            val documentFile = DocumentFile.fromTreeUri(context, usbRootUri) ?: return@withContext
            if (!documentFile.isDirectory) return@withContext

            // Phase A Check
            val cachedIroh = downloadIrohBinary() ?: throw Exception("Failed to retrieve Iroh binary")

            // Phase B: Generate and save identity
            val keyPair = generatePrinterIdentity()
            val privKeyBase64 = Base64.encodeToString(keyPair.private.encoded, Base64.NO_WRAP)
            val pubKeyBase64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)

            // Save to local database
            printerDao.insertPrinter(PrinterEntity(name = printerName, publicKey = pubKeyBase64))

            // File operations helper
            fun createFileSafely(mimeType: String, displayName: String): DocumentFile? {
                documentFile.findFile(displayName)?.delete()
                return documentFile.createFile(mimeType, displayName)
            }
            fun writeStringToFile(uri: Uri, content: String) {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(content.toByteArray(Charsets.UTF_8))
                }
            }

            // 1. Write Iroh Binary
            createFileSafely("application/octet-stream", "iroh")?.let { file ->
                cachedIroh.inputStream().use { input ->
                    context.contentResolver.openOutputStream(file.uri)?.use { output ->
                        input.copyTo(output)
                    }
                }
            }

            // 2. Write Private Key to USB
            createFileSafely("application/octet-stream", "iroh_key.priv")?.let { file ->
                writeStringToFile(file.uri, privKeyBase64)
            }

            // 3. Write mode.txt
            createFileSafely("text/plain", "mode.txt")?.let { file ->
                writeStringToFile(file.uri, mode)
            }

            // 4. Write Bootstrapper Script
            createFileSafely("application/x-sh", "flashforge_init.sh")?.let { file ->
                writeStringToFile(file.uri, getInitScriptContent())
            }

            // 5. Write Uninstall Script blueprint
            createFileSafely("application/x-sh", "uninstall.sh")?.let { file ->
                writeStringToFile(file.uri, getUninstallScriptContent())
            }
        }
    }

    // "Uninstall Module" Interface Mapping
    suspend fun removePrinterAndFormatUsb(usbRootUri: Uri, pubKeyBase64: String) {
        withContext(Dispatchers.IO) {
            val documentFile = DocumentFile.fromTreeUri(context, usbRootUri) ?: return@withContext
            if (!documentFile.isDirectory) return@withContext

            // 1. Wipe root directory
            documentFile.listFiles().forEach { it.delete() }

            // 2. Generate flashforge_init.sh as an uninstallation driver
            val uninstallDriver = documentFile.createFile("application/x-sh", "flashforge_init.sh")
            uninstallDriver?.let { file ->
                context.contentResolver.openOutputStream(file.uri)?.use { output ->
                    output.write(getUninstallScriptContent().toByteArray(Charsets.UTF_8))
                }
            }

            // 3. Drop from local database
            printerDao.deletePrinter(pubKeyBase64)
        }
    }

    private fun getInitScriptContent(): String {
        // Read the actual script content from the application assets or raw resources
        return try {
            context.assets.open("flashforge_init.sh").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "#!/bin/sh\n# Error loading flashforge_init.sh from assets\n"
        }
    }

    private fun getUninstallScriptContent(): String {
        // Read the actual script content from the application assets or raw resources
        return try {
            context.assets.open("uninstall.sh").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            "#!/bin/sh\n# Error loading uninstall.sh from assets\n"
        }
    }
}
