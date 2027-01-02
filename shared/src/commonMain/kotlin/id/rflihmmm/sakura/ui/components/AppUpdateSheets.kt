package id.rflihmmm.sakura.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.GitHubRelease
import id.rflihmmm.sakura.data.normalizeVersionTag
import id.rflihmmm.sakura.i18n.AppLanguage
import id.rflihmmm.sakura.i18n.LocalAppLanguage
import id.rflihmmm.sakura.platform.AppUpdateController
import id.rflihmmm.sakura.platform.AppUpdateInstallResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateAvailableSheet(
    currentVersion: String,
    release: GitHubRelease,
    appUpdateController: AppUpdateController,
    onOpenReleasePage: (String) -> Unit,
    onRemindLater: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isIndonesian = LocalAppLanguage.current == AppLanguage.ID
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf<Float?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val dismissWithAnimation: (() -> Unit) -> Unit = { afterDismiss ->
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    afterDismiss()
                    onDismiss()
                } else {
                    isDismissing = false
                }
            }
        }
    }

    val currentTag = "v${normalizeVersionTag(currentVersion)}"
    val latestTag = "v${normalizeVersionTag(release.tagName)}"
    val releaseNotes = release.body?.trim().orEmpty()
    val canDownloadInApp = appUpdateController.canInstallInApp && release.apkAsset != null

    ModalBottomSheet(
        onDismissRequest = {
            if (!isDownloading) {
                onRemindLater()
                onDismiss()
            }
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol.Filled.Rounded(
                            icon = MaterialSymbols.SYSTEM_UPDATE,
                            size = 24.dp,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndonesian) "Pembaruan Tersedia" else "Update Available",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = "$currentTag → $latestTag",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (releaseNotes.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                    ) {
                        Text(
                            text = if (isIndonesian) "Catatan Perubahan" else "Release Notes",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = releaseNotes,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (isDownloading) {
                val pct = downloadProgress?.let { (it * 100).toInt() }
                Text(
                    text = if (isIndonesian) {
                        if (pct != null) "Mengunduh pembaruan... $pct%" else "Mengunduh pembaruan..."
                    } else {
                        if (pct != null) "Downloading update... $pct%" else "Downloading update..."
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                val progressValue = downloadProgress
                if (progressValue != null) {
                    LinearProgressIndicator(
                        progress = { progressValue },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    color = if (isError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = if (isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { dismissWithAnimation(onRemindLater) },
                    enabled = !isDownloading,
                ) {
                    Text(
                        text = if (isIndonesian) "Nanti" else "Later",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Button(
                    onClick = {
                        val asset = release.apkAsset
                        if (!canDownloadInApp || asset == null) {
                            onOpenReleasePage(release.htmlUrl)
                            return@Button
                        }
                        coroutineScope.launch {
                            isDownloading = true
                            isError = false
                            statusMessage = null
                            downloadProgress = 0f
                            val result = appUpdateController.downloadAndInstallApk(
                                apkUrl = asset.downloadUrl,
                                fileName = asset.name,
                                onProgress = { downloadProgress = it },
                            )
                            isDownloading = false
                            result
                                .onSuccess { installResult ->
                                    statusMessage = when (installResult) {
                                        AppUpdateInstallResult.InstallerLaunched -> if (isIndonesian) {
                                            "Installer dibuka. Ikuti langkah di layar untuk memasang pembaruan."
                                        } else {
                                            "Installer opened. Follow the prompt to install the update."
                                        }
                                        AppUpdateInstallResult.UnknownSourcePermissionRequested -> if (isIndonesian) {
                                            "Izinkan instalasi dari sumber ini, lalu tekan Update Sekarang lagi."
                                        } else {
                                            "Allow installs from this source, then tap Update Now again."
                                        }
                                    }
                                }
                                .onFailure { err ->
                                    isError = true
                                    statusMessage = err.message ?: if (isIndonesian) {
                                        "Gagal mengunduh pembaruan. Coba unduh dari halaman rilis."
                                    } else {
                                        "Failed to download update. Try opening the release page."
                                    }
                                }
                        }
                    },
                    enabled = !isDownloading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = if (isIndonesian) "Update Sekarang" else "Update Now",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewChangelogSheet(
    version: String,
    changelogBody: String,
    onAcknowledge: () -> Unit,
) {
    val isIndonesian = LocalAppLanguage.current == AppLanguage.ID
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    val dismissWithAnimation: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    onAcknowledge()
                } else {
                    isDismissing = false
                }
            }
        }
    }

    val versionLabel = "v${normalizeVersionTag(version)}"

    ModalBottomSheet(
        onDismissRequest = onAcknowledge,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialSymbol.Filled.Rounded(
                            icon = MaterialSymbols.CELEBRATION,
                            size = 24.dp,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndonesian) "Apa yang Baru" else "What's New",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isIndonesian) {
                            "Sakura telah diperbarui ke $versionLabel"
                        } else {
                            "Sakura has been updated to $versionLabel"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    Text(
                        text = changelogBody.trim(),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = dismissWithAnimation,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isIndonesian) "Mengerti" else "Got it",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
