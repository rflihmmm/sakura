package id.rflihmmm.sakura.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import dev.vicart.compose.material.symbols.SymbolIcon
import id.rflihmmm.sakura.data.BackupRepository
import id.rflihmmm.sakura.data.SakuraBackupSnapshot
import id.rflihmmm.sakura.data.SakuraDateTime
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.platform.BackupFileController
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar
import kotlinx.coroutines.launch

@Composable
fun RestoreBackupScreen(
    backupRepository: BackupRepository,
    backupFileController: BackupFileController,
    onRestoreCompleted: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRestoreSnapshot by remember { mutableStateOf<SakuraBackupSnapshot?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            SakuraSubPageTopBar(
                title = strings.settingsRestoreBackup,
                onBackClick = onBackClick,
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item {
                    BackupActionSection(
                        sectionLabel = strings.backupCreateSection,
                        icon = MaterialSymbols.SAVE,
                        title = strings.backupExportTitle,
                        subtitle = strings.backupExportSubtitle,
                        buttonText = strings.backupExportButton,
                        enabled = !isBusy,
                        onButtonClick = {
                            isBusy = true
                            val today = SakuraDateTime.today()
                            val fileName = "sakura-backup-${today.year}${today.month.toString().padStart(2, '0')}${today.day.toString().padStart(2, '0')}.json"
                            val jsonResult = backupRepository.exportToJson(SakuraDateTime.currentTimeMillis())
                            jsonResult.fold(
                                onSuccess = { json ->
                                    backupFileController.exportBackupFile(
                                        suggestedFileName = fileName,
                                        content = json,
                                    ) { exportResult ->
                                        isBusy = false
                                        exportResult.onSuccess {
                                            scope.launch { snackbarHostState.showSnackbar(strings.backupExportSuccess) }
                                        }
                                    }
                                },
                                onFailure = { err ->
                                    isBusy = false
                                    scope.launch {
                                        snackbarHostState.showSnackbar(err.message ?: strings.backupErrorInvalid)
                                    }
                                },
                            )
                        },
                    )
                }

                item {
                    BackupActionSection(
                        sectionLabel = strings.backupRestoreSection,
                        icon = MaterialSymbols.HISTORY,
                        title = strings.backupImportTitle,
                        subtitle = strings.backupImportSubtitle,
                        buttonText = strings.backupImportButton,
                        enabled = !isBusy,
                        onButtonClick = {
                            isBusy = true
                            backupFileController.pickBackupFileForRestore { pickResult ->
                                isBusy = false
                                pickResult.fold(
                                    onSuccess = { json ->
                                        if (json != null) {
                                            backupRepository.parseAndValidate(json).fold(
                                                onSuccess = { snapshot ->
                                                    pendingRestoreSnapshot = snapshot
                                                },
                                                onFailure = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(strings.backupErrorInvalid)
                                                    }
                                                },
                                            )
                                        }
                                    },
                                    onFailure = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(strings.backupErrorInvalid)
                                        }
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    pendingRestoreSnapshot?.let { snapshot ->
        AlertDialog(
            onDismissRequest = { pendingRestoreSnapshot = null },
            title = { Text(strings.backupConfirmTitle) },
            text = {
                Text(
                    strings.backupConfirmBody(
                        snapshot.pockets.size,
                        snapshot.categories.size,
                        snapshot.transactions.size,
                        snapshot.budgets.size,
                    ),
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreSnapshot = null }) {
                    Text(strings.actionCancel)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreSnapshot = null
                        backupRepository.restoreSnapshot(snapshot).fold(
                            onSuccess = {
                                onRestoreCompleted()
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.backupRestoreSuccess)
                                }
                            },
                            onFailure = {
                                scope.launch {
                                    snackbarHostState.showSnackbar(strings.backupErrorInvalid)
                                }
                            },
                        )
                    },
                ) {
                    Text(
                        text = strings.backupConfirmAction,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
        )
    }
}

@Composable
private fun BackupActionSection(
    sectionLabel: String,
    icon: SymbolIcon,
    title: String,
    subtitle: String,
    buttonText: String,
    enabled: Boolean,
    onButtonClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = sectionLabel,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MaterialSymbol.Outlined.Rounded(
                        icon = icon,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 24.dp,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Button(
                    onClick = onButtonClick,
                    enabled = enabled,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = buttonText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
