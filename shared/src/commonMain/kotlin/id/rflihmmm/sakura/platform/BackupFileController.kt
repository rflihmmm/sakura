package id.rflihmmm.sakura.platform

interface BackupFileController {
    fun exportBackupFile(
        suggestedFileName: String,
        content: String,
        onResult: (Result<Unit>) -> Unit,
    )

    fun pickBackupFileForRestore(
        onResult: (Result<String?>) -> Unit,
    )
}

object NoOpBackupFileController : BackupFileController {
    override fun exportBackupFile(
        suggestedFileName: String,
        content: String,
        onResult: (Result<Unit>) -> Unit,
    ) {
        onResult(Result.failure(UnsupportedOperationException("File export is not available")))
    }

    override fun pickBackupFileForRestore(
        onResult: (Result<String?>) -> Unit,
    ) {
        onResult(Result.failure(UnsupportedOperationException("File import is not available")))
    }
}
