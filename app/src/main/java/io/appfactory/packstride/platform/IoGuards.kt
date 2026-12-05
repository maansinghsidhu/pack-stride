package io.appfactory.packstride.platform

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.database.SQLException
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import java.io.ByteArrayOutputStream
import java.io.IOException

internal const val MAX_IMPORT_BYTES: Int = 3 * 1024 * 1024

/** Runs [block] and wraps expected runtime/I/O failures in [Result], always rethrowing [CancellationException]. */
internal inline fun <R> runCatchingCancellable(block: () -> R): Result<R> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    Result.failure(e)
} catch (e: SecurityException) {
    Result.failure(e)
} catch (e: ActivityNotFoundException) {
    Result.failure(e)
} catch (e: SerializationException) {
    Result.failure(e)
} catch (e: IllegalArgumentException) {
    Result.failure(e)
} catch (e: IllegalStateException) {
    Result.failure(e)
} catch (e: SQLException) {
    Result.failure(e)
}

/** Reads UTF-8 text from [uri] up to [maxBytes], failing before allocating unbounded memory. */
internal fun readBoundedUtf8Text(
    contentResolver: ContentResolver,
    uri: Uri,
    maxBytes: Int = MAX_IMPORT_BYTES,
): String {
    val stream =
        contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected file")
    return stream.use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            require(total <= maxBytes) {
                "Selected file exceeds ${maxBytes / (1024 * 1024)} MB limit"
            }
            out.write(buffer, 0, read)
        }
        out.toString(Charsets.UTF_8.name())
    }
}
