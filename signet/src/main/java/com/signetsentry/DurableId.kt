package com.signetsentry

import java.io.File
import java.io.IOException
import java.util.UUID

/** Where the SDK keeps its durable device id. */
interface DurableIdStore {
    fun read(): String?
    fun write(id: String): Boolean
    fun delete(): Boolean
}

/** A single small file. On Android pass a file inside `Context.noBackupFilesDir` so Auto Backup never restores one device's id onto another. */
class FileDurableIdStore(private val file: File) : DurableIdStore {
    override fun read(): String? = try {
        if (file.isFile) file.readText(Charsets.UTF_8).trim().ifEmpty { null } else null
    } catch (e: IOException) {
        null
    }

    override fun write(id: String): Boolean = try {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(id, Charsets.UTF_8)
        tmp.renameTo(file) || run { file.writeText(id, Charsets.UTF_8); tmp.delete(); true }
    } catch (e: IOException) {
        false
    }

    override fun delete(): Boolean = try {
        !file.exists() || file.delete()
    } catch (e: SecurityException) {
        false
    }
}

data class DurableIdResult(val id: String?, val source: String)

object DurableIds {
    const val SOURCE_APP_STORAGE = "app_storage"
    const val SOURCE_UNAVAILABLE = "unavailable"

    fun isValid(value: String): Boolean = try {
        UUID.fromString(value)
        true
    } catch (e: IllegalArgumentException) {
        false
    }

    /** Reuse the stored id; otherwise create one and save it. If nothing can hold it, report "unavailable" so the caller falls back to the ANDROID_ID hash alone. */
    fun resolve(store: DurableIdStore, generate: () -> String = { UUID.randomUUID().toString() }): DurableIdResult {
        val existing = store.read()
        if (existing != null && isValid(existing)) return DurableIdResult(existing, SOURCE_APP_STORAGE)
        val fresh = generate()
        if (store.write(fresh)) {
            val stored = store.read()?.takeIf { isValid(it) } ?: fresh
            return DurableIdResult(stored, SOURCE_APP_STORAGE)
        }
        return DurableIdResult(null, SOURCE_UNAVAILABLE)
    }
}
