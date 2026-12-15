package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.ZenTheme
import com.example.update.AppUpdateManager
import com.example.update.ReleaseInfo
import com.example.update.UpdateState
import kotlin.math.roundToInt

@Composable
fun UpdateAvailableBanner(
    updateState: UpdateState,
    onOpenSheet: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val release = when (updateState) {
        is UpdateState.Available -> updateState.release
        is UpdateState.Downloading -> updateState.release
        is UpdateState.ReadyToInstall -> updateState.release
        is UpdateState.NeedsInstallPermission -> updateState.release
        else -> return
    }

    val statusText = when (updateState) {
        is UpdateState.Downloading -> "İndiriliyor... %${(updateState.progress * 100f).roundToInt()}"
        is UpdateState.ReadyToInstall -> "Kuruluma hazır • Yüklemek için dokun"
        is UpdateState.NeedsInstallPermission -> "Kurulum izni gerekiyor • Dokun"
        else -> "Yeni sürüm ${release.tagName} hazır"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = colors.accentWork.copy(alpha = 0.25f), spotColor = colors.accentWork.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenSheet)
            .testTag("update_available_banner"),
        shape = RoundedCornerShape(20.dp),
        color = colors.dockGlass,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(colors.accentWork.copy(alpha = 0.55f), colors.cardRimDark))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.pastelSage),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Güncelleme",
                    tint = colors.accentWork,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "GitHub Release üzerinden güncelle",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    maxLines = 1
                )
            }
            if (updateState !is UpdateState.Downloading) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Bildirimi gizle",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDetailSheet(
    updateState: UpdateState,
    onStartDownload: () -> Unit,
    onInstallDownloaded: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val release: ReleaseInfo? = when (updateState) {
        is UpdateState.Available -> updateState.release
        is UpdateState.Downloading -> updateState.release
        is UpdateState.ReadyToInstall -> updateState.release
        is UpdateState.NeedsInstallPermission -> updateState.release
        is UpdateState.Error -> updateState.release
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.inkMuted.copy(alpha = 0.35f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (release != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.pastelSage),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = colors.accentWork,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = colors.pastelSage) {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentWork,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            val sizeLabel = AppUpdateManager.formatBytes(release.apkSizeBytes)
                            if (sizeLabel.isNotEmpty()) {
                                Text(
                                    text = sizeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }

                // Release Notes Box
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceSoft,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Sürüm Notları",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted
                        )
                    }
                }

                when (updateState) {
                    is UpdateState.Downloading -> {
                        val pct = (updateState.progress * 100f).roundToInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("APK İndiriliyor...", style = MaterialTheme.typography.labelMedium, color = colors.inkPrimary)
                                Text(
                                    text = "%$pct (${AppUpdateManager.formatBytes(updateState.downloadedBytes)})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.accentWork
                                )
                            }
                            ZenProgressBar(percentage = pct, accentColor = colors.accentWork, height = 8.dp)
                        }
                    }

                    is UpdateState.NeedsInstallPermission -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pastelAmber,
                            border = BorderStroke(1.dp, colors.accentFitness.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Security, null, tint = colors.accentFitness)
                                val appName = stringResource(R.string.app_name)
                                Text(
                                    text = "Android ayarlarından $appName için 'Bu kaynaktan izin ver' seçeneğini açın, ardından 'Yükleyiciyi Aç' butonuna dokunun.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkPrimary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenPermissionSettings,
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("İzin Ayarı")
                            }
                            Button(
                                onClick = onInstallDownloaded,
                                modifier = Modifier.weight(1.3f).height(50.dp).testTag("install_apk_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                            ) {
                                Icon(Icons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Yükleyiciyi Aç", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    is UpdateState.ReadyToInstall -> {
                        Button(
                            onClick = onInstallDownloaded,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("install_apk_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                        ) {
                            Icon(Icons.Outlined.InstallMobile, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Yükleyiciyi Aç (${release.tagName})", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenInBrowser(release.htmlUrl) },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text("GitHub Sayfasında Aç", color = colors.inkPrimary)
                        }
                    }

                    is UpdateState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.pastelPeach,
                            border = BorderStroke(1.dp, colors.accentPrivate.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Outlined.Security, null, tint = colors.accentPrivate)
                                Text(
                                    text = updateState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkPrimary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenInBrowser(release.htmlUrl) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text("GitHub'da Aç", color = colors.inkPrimary)
                            }
                            Button(
                                onClick = onStartDownload,
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                            ) {
                                Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    else -> {
                        Button(
                            onClick = onStartDownload,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("download_update_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("İndir ve Güncelle", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (updateState is UpdateState.Error) {
                Text(
                    text = "Güncelleme Hatası",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary
                )
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.accentPrivate
                )
                Button(
                    onClick = onRetryCheck,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentWork, contentColor = Color.White)
                ) {
                    Text("Tekrar Dene", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
