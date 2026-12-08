package com.notara.player.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.notara.player.data.db.TrackMarkerEntity
import com.notara.player.ui.AbLoopState
import com.notara.player.ui.theme.LocalNotaraColors
import kotlin.math.abs

@Composable
fun WaveformSeekBar(
    amplitudes: List<Float>,
    positionMs: Long,
    durationMs: Long,
    markers: List<TrackMarkerEntity>,
    selectedMarkerId: Long?,
    isPlaying: Boolean = false,
    abLoop: AbLoopState = AbLoopState(),
    onSeek: (Long) -> Unit,
    onMarkerTap: (TrackMarkerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalNotaraColors.current
    val playedPrimary = MaterialTheme.colorScheme.primary
    val playedBright = ext.accentBright
    val unplayedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (ext.isDark) 0.26f else 0.30f)
    val playheadColor = if (ext.isDark) Color(0xFFFFF6E8) else MaterialTheme.colorScheme.onBackground
    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bars = remember(amplitudes) { if (amplitudes.isNotEmpty()) amplitudes else List(72) { 0.18f } }
    // Pre-parse warna seluruh pin SEKALI saat daftar pin berubah (0 alokasi Color.parseColor saat 60fps draw!)
    val parsedMarkers = remember(markers) {
        markers.map { it to parseHexColor(it.colorHex) }
    }

    val activePulse = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "wf_head_pulse")
        val p by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(380, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "p"
        )
        p
    } else 1f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(78.dp)
            .pointerInput(markers, safeDuration) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val hitMarker = markers.minByOrNull { marker ->
                        val mx = (marker.timestampMs.toFloat() / safeDuration) * width
                        abs(offset.x - mx)
                    }
                    if (hitMarker != null) {
                        val mx = (hitMarker.timestampMs.toFloat() / safeDuration) * width
                        if (abs(offset.x - mx) <= 28f) {
                            onMarkerTap(hitMarker)
                            return@detectTapGestures
                        }
                    }
                    val fraction = (offset.x / width).coerceIn(0f, 1f)
                    onSeek((fraction * safeDuration).toLong())
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val fraction = (change.position.x / width).coerceIn(0f, 1f)
                    onSeek((fraction * safeDuration).toLong())
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val topPadding = 22f
        val waveHeight = h - topPadding - 6f
        val centerY = topPadding + waveHeight / 2f

        // Sorotan area A-B Loop jika aktif
        if (abLoop.startMs != null) {
            val sx = ((abLoop.startMs.toFloat() / safeDuration).coerceIn(0f, 1f)) * w
            if (abLoop.endMs != null && abLoop.endMs > abLoop.startMs) {
                val ex = ((abLoop.endMs.toFloat() / safeDuration).coerceIn(0f, 1f)) * w
                drawRoundRect(
                    color = playedPrimary.copy(alpha = 0.16f),
                    topLeft = Offset(sx, topPadding - 4f),
                    size = Size((ex - sx).coerceAtLeast(4f), waveHeight + 6f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            } else {
                drawLine(
                    color = playedPrimary,
                    start = Offset(sx, topPadding - 6f),
                    end = Offset(sx, h - 2f),
                    strokeWidth = 3f
                )
            }
        }

        val slotWidth = w / bars.size
        val barWidth = (slotWidth * 0.56f).coerceAtLeast(2.2f)
        val exactProgressIdx = progress * bars.size
        val activeBarIndex = exactProgressIdx.toInt().coerceIn(0, bars.lastIndex)

        val playedBrush = Brush.verticalGradient(
            colors = listOf(playedBright, playedPrimary, playedPrimary.copy(alpha = 0.82f)),
            startY = topPadding,
            endY = topPadding + waveHeight
        )

        bars.forEachIndexed { index, amp ->
            val x = index * slotWidth + (slotWidth - barWidth) / 2f
            val isHead = index == activeBarIndex
            val pulseScale = if (isHead && isPlaying) activePulse else 1f
            val barH = (amp * waveHeight * pulseScale).coerceIn(4.5f, waveHeight)
            val topY = centerY - barH / 2f
            val barRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

            when {
                index < activeBarIndex -> {
                    drawRoundRect(
                        brush = playedBrush,
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barH),
                        cornerRadius = barRadius
                    )
                }
                index == activeBarIndex -> {
                    val frac = (exactProgressIdx - index).coerceIn(0f, 1f)
                    val blended = lerp(unplayedColor, playedBright, 0.35f + frac * 0.65f)
                    drawRoundRect(
                        color = blended,
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barH),
                        cornerRadius = barRadius
                    )
                }
                else -> {
                    drawRoundRect(
                        color = unplayedColor,
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barH),
                        cornerRadius = barRadius
                    )
                }
            }
        }

        // Playhead halus dengan pendar tipis
        val playheadX = (progress * w).coerceIn(1.5f, w - 1.5f)
        drawLine(
            color = playedPrimary.copy(alpha = 0.35f),
            start = Offset(playheadX, topPadding - 2f),
            end = Offset(playheadX, h - 4f),
            strokeWidth = 6f
        )
        drawLine(
            color = playheadColor.copy(alpha = 0.92f),
            start = Offset(playheadX, topPadding - 2f),
            end = Offset(playheadX, h - 4f),
            strokeWidth = 2.2f
        )

        parsedMarkers.forEach { (marker, pinColor) ->
            val mx = ((marker.timestampMs.toFloat() / safeDuration).coerceIn(0f, 1f)) * w
            val isSelected = marker.id == selectedMarkerId
            val headRadius = if (isSelected) 9f else 6.5f

            drawLine(
                color = pinColor,
                start = Offset(mx, 12f),
                end = Offset(mx, h - 4f),
                strokeWidth = if (isSelected) 3f else 2f
            )
            if (isSelected) {
                drawCircle(color = pinColor.copy(alpha = 0.28f), radius = 15f, center = Offset(mx, 11f))
            }
            drawCircle(color = pinColor, radius = headRadius, center = Offset(mx, 11f))
            if (isSelected) {
                drawCircle(color = Color.White, radius = 3f, center = Offset(mx, 11f))
            }
        }
    }
}

fun parseHexColor(hex: String): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(Color(0xFFF5A64B))
}
