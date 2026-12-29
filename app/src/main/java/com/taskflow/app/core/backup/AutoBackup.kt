package com.taskflow.app.core.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

const val AUTO_BACKUP_FILE_NAME = "taskflow-backup.json"

/** Persisted auto-backup setup, shown in Settings > Backup & restore. */
data class AutoBackupState(
    val enabled: Boolean = false,
    val folderUri: String? = null,
    val folderName: String? = null,
    val lastBackupAt: Long? = null,
    val lastError: String? = null,
)

/**
 * Writes the regular backup JSON into a user-picked folder (SAF tree)
 * as a fixed-name file, so a sync app (Drive etc.) can carry it.
 * Plain DocumentsContract — no new dependency.
 */
object AutoBackupWriter {
    fun folderName(context: Context, treeUri: Uri): String? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri),
        )
        context.contentResolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }
        return null
    }

    /** Creates or truncates [AUTO_BACKUP_FILE_NAME] in the folder. Throws on failure. */
    fun write(context: Context, treeUri: Uri, json: String) {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        var fileUri: Uri? = null
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null, null, null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == AUTO_BACKUP_FILE_NAME) {
                    fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
                    break
                }
            }
        }
        if (fileUri == null) {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            fileUri = DocumentsContract.createDocument(
                resolver, parentUri, BACKUP_MIME_TYPE, AUTO_BACKUP_FILE_NAME,
            ) ?: error("Could not create $AUTO_BACKUP_FILE_NAME in that folder.")
        }
        // "wt" truncates, so the fixed-name file never grows stale tails.
        val output = resolver.openOutputStream(fileUri, "wt")
            ?: error("Could not open $AUTO_BACKUP_FILE_NAME for writing.")
        output.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }
}
