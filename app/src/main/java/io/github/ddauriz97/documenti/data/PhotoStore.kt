package io.github.ddauriz97.documenti.data

import android.content.Context
import io.github.ddauriz97.documenti.security.KeyManager
import java.io.File
import java.util.UUID

/** Foto dei documenti, salvate solo come file cifrati nella memoria privata dell'app. */
class PhotoStore(context: Context) {
    private val dir = File(context.filesDir, "foto").apply { mkdirs() }

    fun save(jpeg: ByteArray): String {
        val name = UUID.randomUUID().toString() + ".enc"
        File(dir, name).writeBytes(KeyManager.encrypt(jpeg))
        return name
    }

    fun load(name: String): ByteArray? =
        runCatching { KeyManager.decrypt(File(dir, name).readBytes()) }.getOrNull()

    fun delete(name: String?) {
        if (name != null) File(dir, name).delete()
    }

    fun allNames(): List<String> = dir.list()?.toList() ?: emptyList()
}
