package com.superdevice.fileexplorer.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps Storage Access Framework access to whatever single folder tree
 * the user has explicitly granted this app via `ACTION_OPEN_DOCUMENT_TREE`.
 *
 * ## Why SAF, not a raw filesystem path
 * Android 10+ ("Scoped Storage") removed the ability for apps to browse
 * arbitrary directories by path -- there is no public API to list
 * `/storage/emulated/0/` or similar anymore. The only sanctioned way to
 * get broad, persistent read/write access to a folder the user picks is
 * SAF: the user explicitly chooses a folder via the system picker, and
 * the app is granted a persistable `Uri` permission scoped to exactly
 * that tree (and nothing else on the device). `MANAGE_EXTERNAL_STORAGE`
 * exists as an alternative but requires special Play Console review and
 * is the kind of broad, hard-to-justify permission this project's
 * "request only what's needed, explain why" philosophy avoids.
 *
 * ## What this means for the feature
 * A device can only ever share ONE folder tree (whatever the user last
 * picked via [SharedFolderPreferences]), not their whole storage. A peer
 * browsing this device sees only that tree's contents. This is a
 * deliberate scope boundary, not a missing feature -- it mirrors how
 * every other SAF-based file-sharing flow on Android works.
 *
 * All paths passed into this class's functions are relative to the
 * granted tree's root (e.g. `"Photos/2024/img.jpg"`), never absolute.
 */
@Singleton
class SafFileAccess @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
) {

    fun listChildren(treeUri: Uri, relativePath: String): List<RemoteFileEntry> {
        val dir = resolve(treeUri, relativePath) ?: return emptyList()
        if (!dir.isDirectory) return emptyList()

        return dir.listFiles().mapNotNull { child ->
            val name = child.name ?: return@mapNotNull null
            val childPath = if (relativePath.isEmpty()) name else "$relativePath/$name"
            RemoteFileEntry(
                name = name,
                path = childPath,
                isDirectory = child.isDirectory,
                sizeBytes = if (child.isDirectory) 0L else child.length(),
                lastModifiedEpochMs = child.lastModified(),
            )
        }.sortedWith(compareByDescending<RemoteFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun delete(treeUri: Uri, relativePath: String): Result<Unit> {
        val target = resolve(treeUri, relativePath)
            ?: return Result.failure(NoSuchElementException("Not found: $relativePath"))
        return if (target.delete()) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("The system denied deleting this item"))
        }
    }

    fun rename(treeUri: Uri, relativePath: String, newName: String): Result<Unit> {
        val target = resolve(treeUri, relativePath)
            ?: return Result.failure(NoSuchElementException("Not found: $relativePath"))
        return if (target.renameTo(newName)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("The system denied renaming this item"))
        }
    }

    fun openInputStream(treeUri: Uri, relativePath: String): InputStream? {
        val file = resolve(treeUri, relativePath) ?: return null
        if (file.isDirectory) return null
        return context.contentResolver.openInputStream(file.uri)
    }

    fun fileSize(treeUri: Uri, relativePath: String): Long =
        resolve(treeUri, relativePath)?.length() ?: 0L

    fun displayNameForTree(treeUri: Uri): String =
        DocumentFile.fromTreeUri(context, treeUri)?.name ?: treeUri.lastPathSegment ?: "Shared folder"

    /** Walks [relativePath]'s segments from the tree root, one `findFile()` call per segment. Returns null if any segment doesn't exist. */
    private fun resolve(treeUri: Uri, relativePath: String): DocumentFile? {
        var current = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        if (relativePath.isEmpty()) return current

        for (segment in relativePath.split('/').filter { it.isNotEmpty() }) {
            current = current.findFile(segment) ?: return null
        }
        return current
    }
}
