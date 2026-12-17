package id.rflihmmm.sakura.ui.settings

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import id.rflihmmm.sakura.data.GitHubUserProfile
import id.rflihmmm.sakura.data.createGitHubUserClient
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.SakuraGroupedCard
import id.rflihmmm.sakura.ui.components.SakuraPillBadge
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar
import id.rflihmmm.sakura.ui.theme.SakuraThemeColor
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.painterResource
import sakura.shared.generated.resources.Res
import sakura.shared.generated.resources.ic_github
import sakura.shared.generated.resources.sakura_app_icon

@Composable
fun AboutAppScreen(
    appVersion: String,
    themeColor: SakuraThemeColor,
    isDarkMode: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val uriHandler = LocalUriHandler.current
    val gitHubClient = remember { createGitHubUserClient() }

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
            maintainers = maintainersDeferred.await()
            contributors = contributorsDeferred.await()
        }
    }

    val versionLabel = remember(appVersion) {
        val trimmed = appVersion.trim()
        when {
            trimmed.isEmpty() -> ""
            trimmed.startsWith("v", ignoreCase = true) -> trimmed
            else -> "v$trimmed"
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(heroGradient),
                ) {
                    if (versionLabel.isNotEmpty()) {
                        SakuraPillBadge(
                            text = versionLabel,
                            containerColor = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 18.dp, end = 18.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.sakura_app_icon),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = strings.appName,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cardTextColor,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = strings.settingsAboutDescription,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            textAlign = TextAlign.Center,
                            color = cardTextColor.copy(alpha = 0.9f),
                        )
                    }
                }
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
