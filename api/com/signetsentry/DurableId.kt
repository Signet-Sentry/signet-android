package com.signetsentry

import java.io.File

/**
 * Where the SDK keeps its durable device id.
 *
 * This is an API stub published for IDE source navigation. The running code is the published AAR.
 */
interface DurableIdStore {
    fun read(): String?
    fun write(id: String): Boolean
    fun delete(): Boolean
}

/** A single small file. On Android pass a file inside `Context.noBackupFilesDir`. */
class FileDurableIdStore(file: File) : DurableIdStore {
    override fun read(): String? = throw NotImplementedError()
    override fun write(id: String): Boolean = throw NotImplementedError()
    override fun delete(): Boolean = throw NotImplementedError()
}

/** The outcome of looking up (or creating) the durable id. */
data class DurableIdResult(val id: String?, val source: String)

/** Helpers for the durable device id. */
object DurableIds {
    const val SOURCE_APP_STORAGE = "app_storage"
    const val SOURCE_UNAVAILABLE = "unavailable"

    fun isValid(value: String): Boolean = throw NotImplementedError()
    fun resolve(store: DurableIdStore, generate: () -> String = { "" }): DurableIdResult = throw NotImplementedError()
}
