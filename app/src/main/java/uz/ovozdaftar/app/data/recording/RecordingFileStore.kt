package uz.ovozdaftar.app.data.recording

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Closeable
import java.io.File
import java.io.IOException
import javax.inject.Singleton

/** Stores captures in app-private files; only explicit sharing grants a receiving app access. */
@Singleton
class RecordingFileStore(
    @ApplicationContext private val context: Context,
) {
    @Throws(IOException::class)
    fun createPending(displayName: String): RecordingOutput {
        val directory = File(context.filesDir, RECORDINGS_DIRECTORY)
        if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) {
            throw IOException("Cannot create recordings directory")
        }

        val file = File(directory, safeFileName(displayName))
        if (!file.createNewFile()) throw IOException("A recording with this name already exists")
        val descriptor = try {
            ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_TRUNCATE,
            )
        } catch (error: Throwable) {
            file.delete()
            throw error
        }
        return RecordingOutput(context, Uri.fromFile(file), descriptor, file)
    }

    /** Returns false if the URI is invalid, outside app-owned storage, or could not be deleted. */
    fun delete(uriText: String): Boolean {
        val uri = runCatching { Uri.parse(uriText) }.getOrNull() ?: return false
        if (uri.scheme == "content") {
            if (uri.authority != MEDIA_AUTHORITY) return false
            return runCatching { context.contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
        }
        val file = managedFile(uri) ?: return false
        return !file.exists() || runCatching { file.delete() }.getOrDefault(false)
    }

    /** Renames a private file and returns its new URI; old MediaStore entries remain supported. */
    @Throws(IOException::class)
    fun rename(uriText: String, newName: String): String {
        val uri = runCatching { Uri.parse(uriText) }.getOrNull() ?: throw IOException("Invalid recording URI")
        val safeName = safeFileName(newName)
        if (uri.scheme == "content") {
            if (uri.authority != MEDIA_AUTHORITY) throw IOException("Unsupported recording provider")
            val updated = context.contentResolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Audio.Media.DISPLAY_NAME, safeName) },
                null,
                null,
            )
            if (updated <= 0) throw IOException("Could not rename the audio file")
            return uri.toString()
        }

        val current = managedFile(uri) ?: throw IOException("Recording is outside app-owned storage")
        val parent = current.parentFile ?: throw IOException("Recording has no parent directory")
        val target = uniqueDestination(parent, safeName, current)
        if (target.absolutePath == current.absolutePath) return Uri.fromFile(current).toString()
        if (!current.renameTo(target)) throw IOException("Could not rename the audio file")
        return Uri.fromFile(target).toString()
    }

    private fun managedFile(uri: Uri): File? {
        if (uri.scheme != "file") return null
        val path = uri.path ?: return null
        return runCatching {
            val file = File(path).canonicalFile
            val root = File(context.filesDir, RECORDINGS_DIRECTORY).canonicalFile
            file.takeIf { it.path.startsWith(root.path + File.separator) }
        }.getOrNull()
    }

    private fun uniqueDestination(parent: File, name: String, current: File): File {
        val direct = File(parent, name)
        if (direct.absolutePath == current.absolutePath || !direct.exists()) return direct
        val extensionStart = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
        val base = name.substring(0, extensionStart)
        val extension = name.substring(extensionStart)
        var suffix = 1
        var candidate: File
        do {
            candidate = File(parent, "${base}_$suffix$extension")
            suffix++
        } while (candidate.exists())
        return candidate
    }

    private fun safeFileName(value: String): String {
        val cleaned = value.map { character ->
            if (character.isLetterOrDigit() || character in "._+-") character else '_'
        }.joinToString("").trim('_').take(MAX_FILENAME_LENGTH)
        return cleaned.takeUnless { it.isBlank() || it == "." || it == ".." } ?: DEFAULT_FILENAME
    }

    companion object {
        private const val RECORDINGS_DIRECTORY = "recordings"
        private const val MEDIA_AUTHORITY = "media"
        private const val MAX_FILENAME_LENGTH = 160
        private const val DEFAULT_FILENAME = "recording.m4a"
    }
}

class RecordingOutput internal constructor(
    private val context: Context,
    val uri: Uri,
    private val descriptor: ParcelFileDescriptor,
    private val privateFile: File?,
) : Closeable {
    val fileDescriptor get() = descriptor.fileDescriptor
    private var isClosed = false

    fun publish(): Uri {
        closeDescriptor()
        if (uri.scheme == "content") {
            val updated = context.contentResolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                null,
                null,
            )
            if (updated <= 0) throw IOException("Could not publish the audio file")
        } else {
            val file = privateFile ?: throw IOException("The private audio file is missing")
            if (!file.isFile || file.length() <= 0L) throw IOException("The audio file is empty")
        }
        return uri
    }

    fun discard() {
        runCatching { closeDescriptor() }
        if (uri.scheme == "content") {
            runCatching { context.contentResolver.delete(uri, null, null) }
        } else {
            privateFile?.let { runCatching { it.delete() } }
        }
    }

    override fun close() = closeDescriptor()

    private fun closeDescriptor() {
        if (!isClosed) {
            isClosed = true
            descriptor.close()
        }
    }
}
