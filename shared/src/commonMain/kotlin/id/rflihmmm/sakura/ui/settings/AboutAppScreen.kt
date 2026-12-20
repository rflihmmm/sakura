package id.rflihmmm.sakura.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import dev.vicart.compose.material.symbols.SymbolIcon
import id.rflihmmm.sakura.config.SakuraCreditsConfig
import id.rflihmmm.sakura.data.GitHubRelease
import id.rflihmmm.sakura.data.GitHubUserProfile
import id.rflihmmm.sakura.data.createGitHubUserClient
import id.rflihmmm.sakura.data.isNewerVersion
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.AppUpdateController
import id.rflihmmm.sakura.platform.AppUpdateInstallResult
import id.rflihmmm.sakura.platform.NoOpAppUpdateController
import id.rflihmmm.sakura.ui.components.SakuraGroupedCard
import id.rflihmmm.sakura.ui.components.SakuraPillBadge
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.ic_github
import sakura.shared.generated.resources.sakura_app_icon

private sealed interface AppUpdateUiState {
    data object Checking : AppUpdateUiState
    data class UpToDate(val latestRelease: GitHubRelease?) : AppUpdateUiState
    data class UpdateAvailable(
        val release: GitHubRelease,
        val permissionNotice: Boolean = false,
    ) : AppUpdateUiState
    data class Downloading(
        val release: GitHubRelease,
        val progress: Float? = null,
    ) : AppUpdateUiState
    data object Error : AppUpdateUiState
}

@Composable
fun AboutAppScreen(
    appVersion: String,
    themeColor: SakuraThemeColor,
    isDarkMode: Boolean,
    appUpdateController: AppUpdateController = NoOpAppUpdateController,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val gitHubClient = remember { createGitHubUserClient() }
    val repositoryUrl = remember { "https://github.com/${SakuraCreditsConfig.REPOSITORY}" }

    var maintainers by remember {
        mutableStateOf(
            SakuraCreditsConfig.maintainers.map { username ->
                GitHubUserProfile(
                    login = username,
                    htmlUrl = "https://github.com/$username",
                )
            },
        )
    }
    var contributors by remember {
        mutableStateOf<List<GitHubUserProfile>>(emptyList())
    }
    var updateState by remember { mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Checking) }

    val versionLabel = remember(appVersion) {
        val trimmed = appVersion.trim()
        when {
            trimmed.isEmpty() -> ""
            trimmed.startsWith("v", ignoreCase = true) -> trimmed
            else -> "v$trimmed"
        }
    }

    suspend fun checkForUpdates() {
        updateState = AppUpdateUiState.Checking
        val result = gitHubClient.fetchLatestRelease(SakuraCreditsConfig.REPOSITORY)
        updateState = result.fold(
            onSuccess = { release ->
                if (release != null && isNewerVersion(appVersion, release.tagName)) {
                    AppUpdateUiState.UpdateAvailable(release = release)
                } else {
                    AppUpdateUiState.UpToDate(latestRelease = release)
                }
            },
            onFailure = {
                AppUpdateUiState.Error
            },
        )
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            val maintainersDeferred = async {
                SakuraCreditsConfig.maintainers.map { username ->
                    async {
                        gitHubClient.fetchUser(username).getOrElse {
                            GitHubUserProfile(login = username, htmlUrl = "https://github.com/$username")
                        }
                    }
                }.awaitAll()
            }
            val contributorsDeferred = async {
                val raw = gitHubClient.fetchRepoContributors(SakuraCreditsConfig.REPOSITORY)
                    .getOrDefault(emptyList())
                    .filterNot { SakuraCreditsConfig.isMaintainer(it.login) }
                raw.map { member ->
                    async {
                        gitHubClient.fetchUser(member.login).getOrDefault(member)
                    }
                }.awaitAll()
            }
            val updateDeferred = async {
                checkForUpdates()
            }
            maintainers = maintainersDeferred.await()
            contributors = contributorsDeferred.await()
            updateDeferred.await()
        }
    }

    // Swap hero card colors between light and dark mode:
    // Light mode uses the dark-scheme primary/onPrimary; dark mode uses the light-scheme primary/onPrimary.
    val cardPrimary = if (isDarkMode) themeColor.primaryLight else themeColor.primaryDark
    val cardGradientTarget = if (isDarkMode) themeColor.onPrimaryContainerLight else themeColor.primaryContainerDark
    val cardTextColor = if (isDarkMode) Color.White else Color(0xFF1A0F14)
    val heroGradient = Brush.linearGradient(
        colors = listOf(cardPrimary, lerp(cardPrimary, cardGradientTarget, 0.28f)),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
    ) {
        SakuraSubPageTopBar(
            title = strings.settingsAboutApp,
            onBackClick = onBackClick,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                AboutHeroCard(
                    appName = strings.appName,
                    description = strings.settingsAboutDescription,
                    versionLabel = versionLabel,
                    repositoryName = SakuraCreditsConfig.REPOSITORY,
                    repositoryContentDescription = strings.aboutUpdate.repositoryLabel,
                    heroGradient = heroGradient,
                    cardTextColor = cardTextColor,
                    onOpenRepository = { uriHandler.openUri(repositoryUrl) },
                )
            }

            item {
                CreditsSectionHeader(
                    title = strings.aboutUpdate.sectionTitle,
                    subtitle = strings.aboutUpdate.sectionSubtitle,
                )
            }

            item {
                AppUpdateCard(
                    state = updateState,
                    currentVersionLabel = versionLabel,
                    canInstallInApp = appUpdateController.canInstallInApp,
                    onCheckForUpdates = {
                        scope.launch { checkForUpdates() }
                    },
                    onOpenReleasePage = { url -> uriHandler.openUri(url) },
                    onDownloadAndInstall = { release ->
                        val asset = release.apkAsset
                        if (asset == null) {
                            uriHandler.openUri(release.htmlUrl)
                            return@AppUpdateCard
                        }
                        scope.launch {
                            updateState = AppUpdateUiState.Downloading(release = release, progress = 0f)
                            val installResult = appUpdateController.downloadAndInstallApk(
                                apkUrl = asset.downloadUrl,
                                fileName = asset.name,
                                onProgress = { progress ->
                                    updateState = AppUpdateUiState.Downloading(
                                        release = release,
                                        progress = progress,
                                    )
                                },
                            )
                            updateState = installResult.fold(
                                onSuccess = { outcome ->
                                    when (outcome) {
                                        AppUpdateInstallResult.InstallerLaunched ->
                                            AppUpdateUiState.UpdateAvailable(release = release)
                                        AppUpdateInstallResult.UnknownSourcePermissionRequested ->
                                            AppUpdateUiState.UpdateAvailable(
                                                release = release,
                                                permissionNotice = true,
                                            )
                                    }
                                },
                                onFailure = {
                                    AppUpdateUiState.Error
                                },
                            )
                        }
                    },
                )
            }

            if (maintainers.isNotEmpty()) {
                item {
                    CreditsSectionHeader(
                        title = strings.aboutMaintainerTitle,
                        subtitle = strings.aboutMaintainerSubtitle,
                    )
                }

                items(maintainers, key = { "maintainer_${it.login}" }) { profile ->
                    GitHubMemberCard(
                        profile = profile,
                        onOpenUrl = { url -> uriHandler.openUri(url) },
                    )
                }
            }

            if (contributors.isNotEmpty()) {
                item {
                    CreditsSectionHeader(
                        title = strings.aboutContributorsTitle,
                        subtitle = strings.aboutContributorsSubtitle,
                    )
                }

                items(contributors, key = { "contributor_${it.login}" }) { profile ->
                    GitHubMemberCard(
                        profile = profile,
                        onOpenUrl = { url -> uriHandler.openUri(url) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutHeroCard(
    appName: String,
    description: String,
    versionLabel: String,
    repositoryName: String,
    repositoryContentDescription: String,
    heroGradient: Brush,
    cardTextColor: Color,
    onOpenRepository: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (versionLabel.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        SakuraPillBadge(
                            text = versionLabel,
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cardTextColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.16f)),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.sakura_app_icon),
                        contentDescription = appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(88.dp)
                            .clip(RoundedCornerShape(22.dp)),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appName,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cardTextColor,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = description,
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                    color = cardTextColor.copy(alpha = 0.9f),
                )

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = CircleShape,
                    color = cardTextColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenRepository),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_github),
                            contentDescription = null,
                            tint = cardTextColor,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = repositoryName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cardTextColor,
                        )
                        MaterialSymbol.Outlined.Rounded(
                            icon = MaterialSymbols.OPEN_IN_NEW,
                            tint = cardTextColor.copy(alpha = 0.85f),
                            size = 15.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUpdateCard(
    state: AppUpdateUiState,
    currentVersionLabel: String,
    canInstallInApp: Boolean,
    onCheckForUpdates: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onDownloadAndInstall: (GitHubRelease) -> Unit,
) {
    val updateStrings = sakuraStrings().aboutUpdate

    SakuraGroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state) {
                AppUpdateUiState.Checking -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = updateStrings.checking,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (currentVersionLabel.isNotEmpty()) {
                                Text(
                                    text = updateStrings.currentVersion(currentVersionLabel),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                is AppUpdateUiState.UpToDate -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.CHECK_CIRCLE,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                size = 22.dp,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.latestRelease == null) {
                                    updateStrings.noRelease
                                } else {
                                    updateStrings.upToDate
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (currentVersionLabel.isNotEmpty()) {
                                Text(
                                    text = updateStrings.currentVersion(currentVersionLabel),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onCheckForUpdates),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MaterialSymbol.Outlined.Rounded(
                                    icon = MaterialSymbols.REFRESH,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 16.dp,
                                )
                                Text(
                                    text = updateStrings.checkAgain,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                is AppUpdateUiState.UpdateAvailable -> {
                    val release = state.release
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            MaterialSymbol.Filled.Rounded(
                                icon = MaterialSymbols.SYSTEM_UPDATE,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                size = 22.dp,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = updateStrings.availableTitle(release.tagName),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val subtitleText = release.name
                                ?.takeIf { !it.equals(release.tagName, ignoreCase = true) }
                                ?: currentVersionLabel.takeIf { it.isNotEmpty() }
                                    ?.let { updateStrings.currentVersion(it) }
                            if (subtitleText != null) {
                                Text(
                                    text = subtitleText,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val notes = release.body?.trim().orEmpty()
                    if (notes.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = updateStrings.releaseNotes,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = notes,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (state.permissionNotice) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = updateStrings.permissionRequired,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }

                    val apkAsset = release.apkAsset
                    val canDownloadApk = canInstallInApp && apkAsset != null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                if (canDownloadApk) {
                                    onDownloadAndInstall(release)
                                } else {
                                    onOpenReleasePage(release.htmlUrl)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.weight(1f),
                        ) {
                            MaterialSymbol.Outlined.Rounded(
                                icon = if (canDownloadApk) MaterialSymbols.DOWNLOAD else MaterialSymbols.OPEN_IN_NEW,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                size = 18.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (canDownloadApk) {
                                    val sizeLabel = formatMegabytes(apkAsset.sizeBytes)
                                    if (sizeLabel != null) {
                                        "${updateStrings.downloadInstall} ($sizeLabel)"
                                    } else {
                                        updateStrings.downloadInstall
                                    }
                                } else {
                                    updateStrings.openRelease
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (canDownloadApk) {
                            OutlinedButton(
                                onClick = { onOpenReleasePage(release.htmlUrl) },
                                shape = CircleShape,
                            ) {
                                MaterialSymbol.Outlined.Rounded(
                                    icon = MaterialSymbols.OPEN_IN_NEW,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 18.dp,
                                )
                            }
                        }
                    }
                }

                is AppUpdateUiState.Downloading -> {
                    val percent = state.progress?.let { (it * 100f).toInt().coerceIn(0, 100) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = updateStrings.downloading(percent),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.progress != null) {
                            LinearProgressIndicator(
                                progress = { state.progress.coerceIn(0f, 1f) },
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
                    }
                }

                AppUpdateUiState.Error -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            MaterialSymbol.Outlined.Rounded(
                                icon = MaterialSymbols.ERROR_OUTLINE,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                size = 22.dp,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = updateStrings.error,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (currentVersionLabel.isNotEmpty()) {
                                Text(
                                    text = updateStrings.currentVersion(currentVersionLabel),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onCheckForUpdates),
                        ) {
                            Text(
                                text = updateStrings.retry,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String? {
    if (bytes <= 0L) return null
    val tenths = (bytes * 10L) / (1024L * 1024L)
    val whole = tenths / 10L
    val frac = tenths % 10L
    return "$whole.$frac MB"
}

@Composable
private fun CreditsSectionHeader(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun GitHubMemberCard(
    profile: GitHubUserProfile,
    onOpenUrl: (String) -> Unit,
) {
    SakuraGroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatarBitmap = profile.avatarBitmap
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = profile.name ?: profile.login,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = MaterialSymbols.PERSON,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 24.dp,
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name ?: profile.login,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "@${profile.login}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                profile.htmlUrl?.let { url ->
                    MaintainerGitHubIconButton(
                        onClick = { onOpenUrl(url) },
                    )
                }
                profile.blogUrl?.let { url ->
                    MaintainerLinkIconButton(
                        icon = MaterialSymbols.LANGUAGE,
                        onClick = { onOpenUrl(url) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MaintainerGitHubIconButton(
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(Res.drawable.ic_github),
                contentDescription = "GitHub",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun MaintainerLinkIconButton(
    icon: SymbolIcon,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            MaterialSymbol.Outlined.Rounded(
                icon = icon,
                tint = MaterialTheme.colorScheme.primary,
                size = 20.dp,
            )
        }
    }
}
