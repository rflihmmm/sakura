package id.rflihmmm.sakura.platform

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class AndroidBackupFileController(
    private val activity: ComponentActivity,
) : BackupFileController {
    private var pendingExportContent: String? = null
    private var pendingExportCallback: ((Result<Unit>) -> Unit)? = null
    private var pendingImportCallback: ((Result<String?>) -> Unit)? = null

    private val createDocumentLauncher = activity.registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val content = pendingExportContent
        val callback = pendingExportCallback
        pendingExportContent = null
        pendingExportCallback = null
        if (callback == null) return@registerForActivityResult
        if (uri == null || content == null) {
            callback(Result.failure(BackupCancelledException()))
            return@registerForActivityResult
        }
        val result = runCatching {
            activity.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open output stream")
        }
        callback(result)
    }

    private val openDocumentLauncher = activity.registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val callback = pendingImportCallback
        pendingImportCallback = null
        if (callback == null) return@registerForActivityResult
        if (uri == null) {
            callback(Result.success(null))
            return@registerForActivityResult
        }
        val result = runCatching {
            activity.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to read selected file")
        }
        callback(result)
    }

    override fun exportBackupFile(
        suggestedFileName: String,
        content: String,
        onResult: (Result<Unit>) -> Unit,
    ) {
        pendingExportContent = content
        pendingExportCallback = onResult
        createDocumentLauncher.launch(suggestedFileName)
    }

    override fun pickBackupFileForRestore(
        onResult: (Result<String?>) -> Unit,
    ) {
        pendingImportCallback = onResult
        openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }
}

class BackupCancelledException : Exception("Cancelled")
