package com.example.bif0.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bif0.data.update.AppUpdateUiState
import com.example.bif0.ui.theme.ExpressiveShapes

@Composable
fun AboutFooterCard(
    installedVersion: String,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.BentoCardShape)
            .clickable(onClick = onOpenAbout),
        shape = ExpressiveShapes.BentoCardShape,
        color = colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(ExpressiveShapes.CloverBadgeShape)
                    .background(colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Auris Daniel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "BIF Pulse v$installedVersion",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = ExpressiveShapes.PillShape,
                color = colorScheme.secondaryContainer
            ) {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun AboutBifPulseDialog(
    installedVersion: String,
    updateState: AppUpdateUiState,
    onCheckForUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = colorScheme.surfaceContainerHigh,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(ExpressiveShapes.ScallopedBadgeShape)
                    .background(colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "BIF Pulse v$installedVersion",
                style = MaterialTheme.typography.headlineSmall,
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Developer · Auris Daniel",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = "USDT/BIF Buy & Sell rate tracker, period-growth comparisons, and dual home screen widgets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )

                // In-app Update Status & Action Row
                val statusLabel = when (updateState) {
                    is AppUpdateUiState.Idle -> "Check for updates"
                    is AppUpdateUiState.Checking -> "Checking…"
                    is AppUpdateUiState.UpToDate -> "Up to date (v${updateState.currentVersion})"
                    is AppUpdateUiState.Available -> "Update v${updateState.info.latestVersion} ready · Tap to download"
                    is AppUpdateUiState.Downloading -> "Downloading… ${updateState.progressPercent}%"
                    is AppUpdateUiState.ReadyToInstall -> "v${updateState.info.latestVersion} ready · Tap to install"
                    is AppUpdateUiState.Error -> "${updateState.message} · Tap to retry"
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = when (updateState) {
                        is AppUpdateUiState.Available,
                        is AppUpdateUiState.ReadyToInstall -> colorScheme.tertiaryContainer
                        else -> colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            enabled = updateState !is AppUpdateUiState.Checking &&
                                updateState !is AppUpdateUiState.Downloading
                        ) {
                            when (updateState) {
                                is AppUpdateUiState.Available -> onDownloadUpdate()
                                is AppUpdateUiState.ReadyToInstall -> onInstallUpdate()
                                else -> onCheckForUpdate()
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = when (updateState) {
                                is AppUpdateUiState.Available,
                                is AppUpdateUiState.ReadyToInstall -> colorScheme.onTertiaryContainer
                                else -> colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = when (updateState) {
                                is AppUpdateUiState.Available,
                                is AppUpdateUiState.ReadyToInstall -> colorScheme.onTertiaryContainer
                                else -> colorScheme.onSurface
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = colorScheme.surfaceContainerHighest
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "GitHub · daniel-17gr/BIF0",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
