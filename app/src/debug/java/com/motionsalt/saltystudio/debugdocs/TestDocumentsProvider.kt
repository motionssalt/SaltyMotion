package com.motionsalt.saltystudio.debugdocs

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import java.io.File

class TestDocumentsProvider : DocumentsProvider() {
    private val dir get() = File(context!!.cacheDir, "testdocs").apply { mkdirs() }
    private fun file(id: String) = if (id == "root") dir else File(dir, id.removePrefix("root/"))
    private val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_FLAGS, Document.COLUMN_SIZE)

    private fun MatrixCursor.row(id: String) {
        val f = file(id)
        addRow(arrayOf<Any>(id, f.name, if (f.isDirectory) Document.MIME_TYPE_DIR else "video/mp4", if (f.isDirectory) Document.FLAG_DIR_SUPPORTS_CREATE else Document.FLAG_SUPPORTS_WRITE or Document.FLAG_SUPPORTS_DELETE, f.length()))
    }

    override fun onCreate() = true
    override fun queryRoots(projection: Array<out String>?): Cursor = MatrixCursor(arrayOf(Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_FLAGS))
    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor = MatrixCursor(columns).apply { row(documentId) }
    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor =
        MatrixCursor(columns).apply { file(parentDocumentId).listFiles()?.forEach { row("root/${it.name}") } }
    override fun isChildDocument(parentDocumentId: String, documentId: String) = documentId.startsWith(parentDocumentId)
    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        File(dir, displayName).apply { delete(); createNewFile() }
        return "root/$displayName"
    }
    override fun deleteDocument(documentId: String) { file(documentId).delete() }
    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor =
        ParcelFileDescriptor.open(file(documentId), ParcelFileDescriptor.parseMode(mode))
}
