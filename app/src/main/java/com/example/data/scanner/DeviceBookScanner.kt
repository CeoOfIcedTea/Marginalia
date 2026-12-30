package com.example.data.scanner

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.BookDao
import com.example.data.model.BookEntity
import com.example.data.model.BookFormat
import com.example.data.model.BookScanSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DeviceBookScanner(
    private val context: Context,
    private val bookDao: BookDao
) {
    private data class CandidateDocument(
        val uniqueKey: String,
        val uri: Uri,
        val filePath: String?,
        val fileName: String,
        val format: BookFormat,
        val sizeBytes: Long
    )

    sealed interface ImportUriResult {
        data class Imported(val book: BookEntity) : ImportUriResult
        data object RejectedImage : ImportUriResult
        data object Failed : ImportUriResult
    }

    suspend fun scanAllSources(): BookScanSummary = withContext(Dispatchers.IO) {
        bookDao.deleteBooksByFormat(BookFormat.IMAGE)
        val discovered = linkedMapOf<String, CandidateDocument>()

        scanMediaStoreVolumes(discovered)
        scanMountedStorageDirectories(discovered)
        scanPersistedSafTrees(discovered)

        var newlyAdded = 0
        var updatedExisting = 0

        for (candidate in discovered.values) {
            val existing = bookDao.getBookByUniqueKey(candidate.uniqueKey)
                ?: bookDao.findMatchingBook(candidate.fileName, candidate.sizeBytes, candidate.format)

            if (existing != null) {
                val needsMetaRefresh = existing.coverImagePath == null || !File(existing.coverImagePath).exists()
                val refreshed = if (needsMetaRefresh) {
                    val meta = BookMetadataExtractor.extract(
                        context = context,
                        uri = candidate.uri,
                        fileName = candidate.fileName,
                        format = candidate.format,
                        uniqueKey = existing.uniqueKey
                    )
                    existing.copy(
                        uriString = candidate.uri.toString(),
                        filePath = candidate.filePath ?: existing.filePath,
                        fileSizeBytes = if (candidate.sizeBytes > 0) candidate.sizeBytes else existing.fileSizeBytes,
                        coverImagePath = meta.coverImagePath,
                        spineColorArgb = meta.spineColorArgb,
                        spineAccentArgb = meta.spineAccentArgb,
                        totalPages = maxOf(existing.totalPages, meta.totalPages),
                        isAvailable = true
                    )
                } else {
                    existing.copy(
                        uriString = candidate.uri.toString(),
                        filePath = candidate.filePath ?: existing.filePath,
                        fileSizeBytes = if (candidate.sizeBytes > 0) candidate.sizeBytes else existing.fileSizeBytes,
                        isAvailable = true
                    )
                }
                bookDao.updateBook(refreshed)
                updatedExisting++
            } else {
                val meta = BookMetadataExtractor.extract(
                    context = context,
                    uri = candidate.uri,
                    fileName = candidate.fileName,
                    format = candidate.format,
                    uniqueKey = candidate.uniqueKey
                )
                val newBook = BookEntity(
                    uniqueKey = candidate.uniqueKey,
                    uriString = candidate.uri.toString(),
                    filePath = candidate.filePath,
                    fileName = candidate.fileName,
                    title = meta.title,
                    author = meta.author,
                    format = candidate.format,
                    fileSizeBytes = candidate.sizeBytes,
                    totalPages = meta.totalPages,
                    currentPage = 0,
                    coverImagePath = meta.coverImagePath,
                    spineColorArgb = meta.spineColorArgb,
                    spineAccentArgb = meta.spineAccentArgb,
                    addedTimestamp = System.currentTimeMillis(),
                    lastReadTimestamp = 0L,
                    isAvailable = true
                )
                val rowId = bookDao.insertBook(newBook)
                if (rowId > 0) newlyAdded++
            }
        }

        val total = bookDao.getAllBooksOnce().size
        BookScanSummary(
            newlyAdded = newlyAdded,
            updatedExisting = updatedExisting,
            totalInLibrary = total
        )
    }

    suspend fun importSingleUri(uri: Uri): BookEntity? {
        return (importUriWithResult(uri) as? ImportUriResult.Imported)?.book
    }

    suspend fun importUriWithResult(uri: Uri): ImportUriResult = withContext(Dispatchers.IO) {
        val (fileName, sizeBytes) = queryUriNameAndSize(uri)
        val mime = context.contentResolver.getType(uri)
        val header = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(512)
                val read = stream.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: ByteArray(0)
        }.getOrDefault(ByteArray(0))

        val format = DocumentTextExtractors.sniffFormat(header, fileName, mime)
        if (format == BookFormat.IMAGE) {
            return@withContext ImportUriResult.RejectedImage
        }

        val uniqueKey = "uri:$uri"
        val existing = bookDao.getBookByUniqueKey(uniqueKey)
            ?: bookDao.findMatchingBook(fileName, sizeBytes, format)
        if (existing != null) {
            val updated = existing.copy(uriString = uri.toString(), isAvailable = true)
            bookDao.updateBook(updated)
            return@withContext ImportUriResult.Imported(updated)
        }

        val meta = BookMetadataExtractor.extract(
            context = context,
            uri = uri,
            fileName = fileName,
            format = format,
            uniqueKey = uniqueKey
        )
        val entity = BookEntity(
            uniqueKey = uniqueKey,
            uriString = uri.toString(),
            filePath = null,
            fileName = fileName,
            title = meta.title,
            author = meta.author,
            format = format,
            fileSizeBytes = sizeBytes,
            totalPages = meta.totalPages,
            currentPage = 0,
            coverImagePath = meta.coverImagePath,
            spineColorArgb = meta.spineColorArgb,
            spineAccentArgb = meta.spineAccentArgb,
            addedTimestamp = System.currentTimeMillis(),
            lastReadTimestamp = 0L,
            isAvailable = true
        )
        val insertedId = bookDao.insertBook(entity)
        val saved = if (insertedId > 0) entity.copy(id = insertedId) else bookDao.getBookByUniqueKey(uniqueKey)
        if (saved != null) ImportUriResult.Imported(saved) else ImportUriResult.Failed
    }

    private fun scanMediaStoreVolumes(out: MutableMap<String, CandidateDocument>) {
        val volumeNames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { MediaStore.getExternalVolumeNames(context) }.getOrDefault(setOf("external"))
        } else {
            setOf("external")
        }

        val projection = mutableListOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.MIME_TYPE
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            }
            @Suppress("DEPRECATION")
            add(MediaStore.Files.FileColumns.DATA)
        }.toTypedArray()

        val supportedExts = listOf("pdf", "epub", "txt", "docx", "rtf", "md", "markdown", "html", "htm", "fb2", "doc", "cbz")
        val selection = supportedExts.joinToString(" OR ") {
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ?"
        } + " OR ${MediaStore.Files.FileColumns.MIME_TYPE} IN (?, ?, ?)"
        val selectionArgs = (supportedExts.map { "%.$it" } + listOf("application/pdf", "application/epub+zip", "text/plain")).toTypedArray()

        for (volume in volumeNames) {
            val collectionUri = MediaStore.Files.getContentUri(volume)
            runCatching {
                context.contentResolver.query(
                    collectionUri,
                    projection,
                    selection,
                    selectionArgs,
                    null
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                    val mimeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                    @Suppress("DEPRECATION")
                    val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)

                    while (cursor.moveToNext()) {
                        val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                        val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                        val resolvedName = name ?: filePath?.substringAfterLast('/') ?: continue
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null

                        val format = BookFormat.fromExtension(resolvedName.substringAfterLast('.', ""))
                            ?: inferFormatFromMime(mime)
                            ?: continue

                        val contentUri = Uri.withAppendedPath(collectionUri, id.toString())
                        val key = if (!filePath.isNullOrBlank()) "path:$filePath" else "uri:$contentUri"

                        out.putIfAbsent(
                            key,
                            CandidateDocument(
                                uniqueKey = key,
                                uri = contentUri,
                                filePath = filePath,
                                fileName = resolvedName,
                                format = format,
                                sizeBytes = size
                            )
                        )
                    }
                }
            }
        }
    }

    private fun scanMountedStorageDirectories(out: MutableMap<String, CandidateDocument>) {
        val roots = linkedSetOf<File>()
        runCatching {
            @Suppress("DEPRECATION")
            Environment.getExternalStorageDirectory()?.let { roots.add(it) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
                storageManager.storageVolumes.forEach { volume ->
                    volume.directory?.let { roots.add(it) }
                }
            }
        }
        runCatching {
            context.getExternalFilesDirs(null).filterNotNull().forEach { appDir ->
                val path = appDir.absolutePath
                val androidIdx = path.indexOf("/Android/")
                if (androidIdx > 0) roots.add(File(path.substring(0, androidIdx)))
            }
        }
        for (root in roots) {
            if (root.exists() && root.canRead()) {
                walkDirectorySafe(root, out, depth = 0)
            }
        }
    }

    private fun walkDirectorySafe(
        dir: File,
        out: MutableMap<String, CandidateDocument>,
        depth: Int
    ) {
        if (depth > 8) return
        val name = dir.name
        if (name.startsWith(".") || name == "Android") return

        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            if (child.isDirectory) {
                walkDirectorySafe(child, out, depth + 1)
            } else if (child.isFile && child.canRead() && child.length() > 0L) {
                val format = BookFormat.fromExtension(child.extension) ?: continue
                val canonical = runCatching { child.canonicalPath }.getOrDefault(child.absolutePath)
                val key = "path:$canonical"
                out.putIfAbsent(
                    key,
                    CandidateDocument(
                        uniqueKey = key,
                        uri = Uri.fromFile(child),
                        filePath = canonical,
                        fileName = child.name,
                        format = format,
                        sizeBytes = child.length()
                    )
                )
            }
        }
    }

    private fun scanPersistedSafTrees(out: MutableMap<String, CandidateDocument>) {
        val persisted = context.contentResolver.persistedUriPermissions
        for (perm in persisted) {
            if (!perm.isReadPermission) continue
            val treeUri = perm.uri
            if (!DocumentsContract.isTreeUri(treeUri)) continue
            runCatching {
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                walkSafTree(treeUri, rootDocId, out, depth = 0)
            }
        }
    }

    private fun walkSafTree(
        treeUri: Uri,
        parentDocId: String,
        out: MutableMap<String, CandidateDocument>,
        depth: Int
    ) {
        if (depth > 8) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                while (cursor.moveToNext()) {
                    val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol) else continue
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else ""
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (!displayName.startsWith(".")) walkSafTree(treeUri, docId, out, depth + 1)
                    } else {
                        val format = BookFormat.fromExtension(displayName.substringAfterLast('.', ""))
                            ?: inferFormatFromMime(mime)
                            ?: continue
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        val key = "uri:$docUri"
                        out.putIfAbsent(
                            key,
                            CandidateDocument(
                                uniqueKey = key,
                                uri = docUri,
                                filePath = null,
                                fileName = displayName,
                                format = format,
                                sizeBytes = size
                            )
                        )
                    }
                }
            }
        }
    }

    private fun queryUriNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { name = it }
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private fun inferFormatFromMime(mime: String?): BookFormat? {
        val m = mime?.lowercase() ?: return null
        return when {
            m == "application/pdf" -> BookFormat.PDF
            m == "application/epub+zip" -> BookFormat.EPUB
            m == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> BookFormat.DOCX
            m == "application/msword" -> BookFormat.DOC
            m == "application/rtf" || m == "text/rtf" -> BookFormat.RTF
            m == "text/markdown" -> BookFormat.MD
            m == "text/html" -> BookFormat.HTML
            m == "application/x-cbz" || m == "application/vnd.comicbook+zip" || m == "application/zip" -> BookFormat.CBZ
            m.startsWith("text/") -> BookFormat.TXT
            else -> null
        }
    }
}
