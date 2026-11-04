package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MusicTrack
import com.example.ui.theme.AuroraBgDark
import com.example.ui.theme.AuroraBorderGlow
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraLavender
import com.example.ui.theme.AuroraPurple
import com.example.ui.theme.AuroraSurfaceDark
import com.example.ui.theme.AuroraSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun ServerStatusCard(
    isServerRunning: Boolean,
    serverUrl: String?,
    localIp: String,
    tracks: List<MusicTrack>,
    onShowQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveUrl = serverUrl ?: "http://$localIp:8080"
    var copiedRecently by remember { mutableStateOf(false) }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(1800L)
            copiedRecently = false
        }
    }

    val trackCount = tracks.size
    val alacCount = tracks.count { it.format == "alac" || it.isAlac || it.format == "m4a" }
    val flacCount = tracks.count { it.format == "flac" }
    val losslessCount = alacCount + flacCount + tracks.count { it.format == "wav" }
    val totalBytes = tracks.sumOf { it.sizeBytes }
    val totalSizeFormatted = remember(totalBytes) {
        val gb = totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val mb = totalBytes.toDouble() / (1024.0 * 1024.0)
        when {
            gb >= 1.0 -> "%.2f GB".format(gb)
            mb >= 1.0 -> "%.1f MB".format(mb)
            else -> "0 MB"
        }
    }

    val borderBrush = if (isServerRunning) {
        Brush.linearGradient(
            listOf(AuroraCyan.copy(alpha = 0.55f), AuroraEmerald.copy(alpha = 0.45f), AuroraPurple.copy(alpha = 0.45f))
        )
    } else {
        Brush.linearGradient(listOf(Color(0x26FFFFFF), Color(0x14FFFFFF)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(AuroraSurfaceHigh, AuroraSurfaceDark)
                )
            )
            .border(1.2.dp, borderBrush, RoundedCornerShape(22.dp))
            .padding(18.dp)
            .testTag("server_status_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Telemetry Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isServerRunning) Color(0x2638EF7D) else Color(0x1AFFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = null,
                            tint = if (isServerRunning) AuroraEmerald else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isServerRunning) "WI-FI STREAMING ACTIVE" else "SERVER STANDBY",
                            fontSize = 11.sp,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = if (isServerRunning) AuroraEmerald else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isServerRunning) "Zero-Jitter HTTP Range + ALAC PCM Engine" else "Tap SERVER OFF above to start broadcasting",
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0x389D4EDD), Color(0x2E00F2FE))
                            )
                        )
                        .border(1.dp, AuroraPurple.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "24-BIT / ALAC",
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = AuroraLavender
                    )
                }
            }

            // Interactive Web Access URL Terminal Box
            val urlBoxBorderColor by animateColorAsState(
                targetValue = if (copiedRecently) AuroraEmerald else Color(0x2800F2FE),
                label = "urlBorder"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AuroraBgDark)
                    .border(1.dp, urlBoxBorderColor, RoundedCornerShape(14.dp))
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Aurora Server URL", effectiveUrl))
                        copiedRecently = true
                        Toast.makeText(context, "Copied $effectiveUrl", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("server_url_box")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "WEB PLAYER ENDPOINT",
                                fontSize = 9.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = TextSecondary
                            )
                            if (copiedRecently) {
                                Text(
                                    text = "• COPIED TO CLIPBOARD",
                                    fontSize = 9.sp,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = AuroraEmerald
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = effectiveUrl,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (isServerRunning) AuroraCyan else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Aurora Server URL", effectiveUrl))
                                copiedRecently = true
                                Toast.makeText(context, "Copied $effectiveUrl", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Copy URL",
                                tint = if (copiedRecently) AuroraEmerald else AuroraCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Aurora Lossless Wi-Fi Music Player")
                                    putExtra(Intent.EXTRA_TEXT, "Listen to lossless music on Wi-Fi: $effectiveUrl")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Web Player URL"))
                            },
                            modifier = Modifier.size(38.dp).testTag("btn_share_url")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share URL",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Action Buttons (Minimum 48.dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onShowQr,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_show_qr"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = AuroraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan QR",
                        fontSize = 13.sp,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(effectiveUrl))
                        context.startActivity(browserIntent)
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_open_browser"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuroraCyan,
                        contentColor = AuroraBgDark
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Launch Web Player",
                        fontSize = 13.sp,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            // Telemetry Metrics Grid + Visual Codec Distribution Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricPill(
                    value = "$trackCount",
                    label = "Total Tracks",
                    accentColor = AuroraCyan,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricPill(
                    value = "$losslessCount",
                    label = "Lossless",
                    accentColor = AuroraEmerald,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricPill(
                    value = totalSizeFormatted,
                    label = "Library Size",
                    accentColor = AuroraLavender,
                    modifier = Modifier.weight(1.1f)
                )
            }

            if (trackCount > 0) {
                val alacWeight = (alacCount.toFloat() / trackCount.toFloat()).coerceAtLeast(0.02f)
                val flacWeight = (flacCount.toFloat() / trackCount.toFloat()).coerceAtLeast(0.02f)
                val otherCount = (trackCount - alacCount - flacCount).coerceAtLeast(0)
                val otherWeight = (otherCount.toFloat() / trackCount.toFloat()).coerceAtLeast(0.02f)

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0x1AFFFFFF))
                    ) {
                        if (alacCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(alacWeight)
                                    .fillMaxHeight()
                                    .background(AuroraPurple)
                            )
                        }
                        if (flacCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(flacWeight)
                                    .fillMaxHeight()
                                    .background(AuroraCyan)
                            )
                        }
                        if (otherCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(otherWeight)
                                    .fillMaxHeight()
                                    .background(AuroraEmerald)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ALAC: $alacCount",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AuroraLavender
                        )
                        Text(
                            text = "FLAC: $flacCount",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AuroraCyan
                        )
                        Text(
                            text = "MP3/AAC: $otherCount",
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = AuroraEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricPill(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AuroraBgDark)
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Column {
            Text(
                text = value,
                fontSize = 15.sp,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
