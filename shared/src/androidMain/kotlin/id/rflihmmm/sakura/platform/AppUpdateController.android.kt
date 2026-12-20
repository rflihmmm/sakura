package id.rflihmmm.sakura.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class AndroidAppUpdateController(
    private val context: Context,
) : AppUpdateController {
    override val canInstallInApp: Boolean = true

    override suspend fun downloadAndInstallApk(
        apkUrl: String,
        fileName: String,
        onProgress: (Float?) -> Unit,
    ): Result<AppUpdateInstallResult> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val safeName = fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                // Clean up previous downloaded APKs before fetching the new one.
                updatesDir.listFiles()?.forEach { it.delete() }
                val targetFile = File(updatesDir, safeName)

                downloadFile(apkUrl, targetFile, onProgress)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    !context.packageManager.canRequestPackageInstalls()
                ) {
                    withContext(Dispatchers.Main) {
                        val settingsIntent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}"),
                        ).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(settingsIntent)
                    }
                    return@runCatching AppUpdateInstallResult.UnknownSourcePermissionRequested
                }

                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    targetFile,
                )

                withContext(Dispatchers.Main) {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(contentUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(installIntent)
                }

                AppUpdateInstallResult.InstallerLaunched
            }
        }
    }

    private fun downloadFile(
        fileUrl: String,
        destination: File,
        onProgress: (Float?) -> Unit,
    ) {
        var currentUrl = fileUrl
        var redirects = 0
        var conn: HttpURLConnection

        while (true) {
            conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Sakura-KMP-App")
            }
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    error("Download redirect missing Location header")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            break
        }

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Download failed: HTTP $code")
            }
            val totalBytes = conn.contentLengthLong
            onProgress(if (totalBytes > 0L) 0f else null)

            conn.inputStream.use { input ->
                destination.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastReportedPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val fraction = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            val percent = (fraction * 100).toInt()
                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent
                                onProgress(fraction)
                            }
                        }
                    }
                    output.flush()
                }
            }
            onProgress(1f)
        } finally {
            conn.disconnect()
        }
    }
}
