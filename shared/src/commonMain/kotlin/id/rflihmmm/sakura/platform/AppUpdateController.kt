package id.rflihmmm.sakura.platform

sealed interface AppUpdateInstallResult {
    data object InstallerLaunched : AppUpdateInstallResult
    data object UnknownSourcePermissionRequested : AppUpdateInstallResult
}

interface AppUpdateController {
    val canInstallInApp: Boolean

    suspend fun downloadAndInstallApk(
        apkUrl: String,
        fileName: String,
        onProgress: (Float?) -> Unit,
    ): Result<AppUpdateInstallResult>
}

object NoOpAppUpdateController : AppUpdateController {
    override val canInstallInApp: Boolean = false

    override suspend fun downloadAndInstallApk(
        apkUrl: String,
        fileName: String,
        onProgress: (Float?) -> Unit,
    ): Result<AppUpdateInstallResult> {
        return Result.failure(UnsupportedOperationException("In-app updates are not supported on this platform"))
    }
}
