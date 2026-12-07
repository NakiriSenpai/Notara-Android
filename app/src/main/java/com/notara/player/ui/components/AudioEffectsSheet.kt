package com.notara.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.data.model.EqPreset
import com.notara.player.data.model.ReverbOption
import com.notara.player.ui.i18n.LocalNotaraStrings
import com.notara.player.ui.theme.LocalNotaraColors
import com.notara.player.ui.theme.NotaraMono
import kotlin.math.roundToInt

private val eqShortLabels = listOf("60Hz", "230", "910", "3.6k", "14k")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEffectsSheet(
    state: AudioEffectsState,
    hasActiveTrack: Boolean = false,
    hasCustomTrackProfile: Boolean = false,
    onSaveTrackProfile: () -> Unit = {},
    onClearTrackProfile: () -> Unit = {},
    onDismiss: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onLimiterChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onPresetSelect: (EqPreset) -> Unit,
    onEqBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onReverbSelect: (ReverbOption) -> Unit,
    onResetAll: () -> Unit
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Studio Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.dspConsoleEyebrow,
                        style = NotaraMono.eyebrow,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.effectsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TextButton(onClick = onResetAll) {
                    Text(strings.resetBtn, style = NotaraMono.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            // Per-Track Audio Profile Quick Save / Clear
            if (hasActiveTrack) {
                StudioGlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasCustomTrackProfile) strings.trackProfileActiveBadge else strings.perTrackDspTitle,
                            style = if (hasCustomTrackProfile) NotaraMono.eyebrow else MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasCustomTrackProfile) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSaveTrackProfile,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.saveTrackProfileBtn, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (hasCustomTrackProfile) {
                            OutlinedButton(
                                onClick = onClearTrackProfile,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.clearTrackProfileBtn, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 1. Volume Booster + Segmented LED Limiter Meter (selaras website DSP Engine!)
            StudioGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.volumeBooster, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (state.volumePercent > 100) strings.volumeBoostActiveSub else strings.volumeNominalSub,
                            style = NotaraMono.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (state.volumePercent > 130) ext.roseAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.border(
                            1.dp,
                            if (state.volumePercent > 130) ext.roseAccent.copy(alpha = 0.55f) else ext.accentBorder,
                            RoundedCornerShape(999.dp)
                        )
                    ) {
                        Text(
                            text = "${state.volumePercent}%",
                            style = NotaraMono.titleSmall,
                            color = if (state.volumePercent > 130) ext.roseAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // LED Segmented Signal & Limiter Meter (CH L / CH R / LIMIT)
                StudioLedLevelMeter(
                    volumePercent = state.volumePercent,
                    limiterEnabled = state.limiterEnabled
                )

                Spacer(Modifier.height(6.dp))

                Slider(
                    value = state.volumePercent.toFloat(),
                    onValueChange = { onVolumeChange(it.roundToInt()) },
                    valueRange = 0f..200f,
                    colors = SliderDefaults.colors(
                        thumbColor = ext.accentBright,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )

                if (state.volumePercent > 130) {
                    Text(
                        text = strings.boostWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.roseAccent
                    )
                    Spacer(Modifier.height(4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.limiterLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.limiterEnabled, onCheckedChange = onLimiterChange)
                }
            }

            // 2. 5-Band Vertical Studio EQ Faders (selaras Module 02 website!)
            StudioGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.eqLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (state.eqEnabled) "PRESET · ${strings.eqPresetLabel(state.eqPreset).uppercase()}" else strings.eqBypassLabel,
                            style = NotaraMono.eyebrow,
                            color = if (state.eqEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = state.eqEnabled, onCheckedChange = onEqEnabledChange)
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val isSel = state.eqEnabled && state.eqPreset == preset
                        FilterChip(
                            selected = isSel,
                            onClick = { onPresetSelect(preset) },
                            label = { Text(strings.eqPresetLabel(preset), style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 5 Vertical Interactive Faders dalam panel inset gelap
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ext.glassInset)
                        .border(1.dp, ext.hairlineBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.eqBandLevelsDb.forEachIndexed { idx, db ->
                            VerticalEqFader(
                                label = eqShortLabels.getOrElse(idx) { "B$idx" },
                                dbValue = db,
                                enabled = state.eqEnabled,
                                onValueChange = { newDb -> onEqBandChange(idx, newDb) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Tempo, Pitch & Skip Silence
            StudioGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.speedLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "%.2fx".format(state.speed),
                            style = NotaraMono.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (state.speed != 1.0f) {
                            Text(
                                text = "1.0x",
                                style = NotaraMono.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    .clickable { onSpeedChange(1.0f) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Slider(
                    value = state.speed,
                    onValueChange = { onSpeedChange((it * 20).roundToInt() / 20f) },
                    valueRange = 0.5f..2.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.pitchLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "%.2fx".format(state.pitch),
                            style = NotaraMono.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (state.pitch != 1.0f) {
                            Text(
                                text = "1.0x",
                                style = NotaraMono.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    .clickable { onPitchChange(1.0f) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Slider(
                    value = state.pitch,
                    onValueChange = { onPitchChange((it * 20).roundToInt() / 20f) },
                    valueRange = 0.5f..2.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.skipSilenceLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.skipSilence, onCheckedChange = onSkipSilenceChange)
                }
            }

            // 4. Bass Boost & Reverb Space
            StudioGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.bassBoostLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${state.bassBoostStrength / 10}%",
                        style = NotaraMono.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = state.bassBoostStrength.toFloat(),
                    onValueChange = { onBassBoostChange(it.roundToInt()) },
                    valueRange = 0f..1000f
                )

                Spacer(Modifier.height(4.dp))
                Text(strings.reverbLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReverbOption.entries.forEach { option ->
                        FilterChip(
                            selected = state.reverb == option,
                            onClick = { onReverbSelect(option) },
                            label = { Text(strings.reverbOptionLabel(option), style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun StudioGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val ext = LocalNotaraColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ext.glassSurface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun StudioLedLevelMeter(
    volumePercent: Int,
    limiterEnabled: Boolean
) {
    val ext = LocalNotaraColors.current
    val primary = MaterialTheme.colorScheme.primary
    val rose = ext.roseAccent
    val inactive = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val segments = 18
    val signalLit = ((volumePercent / 200f) * segments).roundToInt().coerceIn(0, segments)
    val gainReductionSegments = if (limiterEnabled && volumePercent > 110) {
        (((volumePercent - 110) / 90f) * 9f).roundToInt().coerceIn(1, 9)
    } else 0
    val grDb = if (limiterEnabled && volumePercent > 110) {
        -((volumePercent - 110) * 0.06f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ext.glassInset)
            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        LedRow(label = "OUT L", activeCount = signalLit, total = segments, activeColor = primary, peakColor = rose, inactiveColor = inactive, trailing = if (volumePercent > 100) "+${((volumePercent - 100) * 0.06f).let { "%.1f".format(it) }}dB" else "0.0dB")
        LedRow(label = "OUT R", activeCount = (signalLit - 1).coerceAtLeast(0), total = segments, activeColor = primary, peakColor = rose, inactiveColor = inactive, trailing = if (limiterEnabled) "SAFE" else "RAW")
        LedRow(label = "LIMIT", activeCount = gainReductionSegments, total = segments, activeColor = rose, peakColor = rose, inactiveColor = inactive, trailing = if (grDb < 0f) "%.1f GR".format(grDb) else "0.0 GR")
    }
}

@Composable
private fun LedRow(
    label: String,
    activeCount: Int,
    total: Int,
    activeColor: Color,
    peakColor: Color,
    inactiveColor: Color,
    trailing: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = NotaraMono.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(38.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            val gap = 3.dp.toPx()
            val segW = ((size.width - gap * (total - 1)) / total).coerceAtLeast(2f)
            for (i in 0 until total) {
                val x = i * (segW + gap)
                val color = when {
                    i >= activeCount -> inactiveColor
                    i >= (total * 0.72f).toInt() -> peakColor
                    else -> activeColor
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, 0f),
                    size = Size(segW, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
        Text(
            text = trailing,
            style = NotaraMono.eyebrow,
            color = if (activeCount > 0 && label == "LIMIT") peakColor else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(46.dp)
        )
    }
}

@Composable
private fun VerticalEqFader(
    label: String,
    dbValue: Int,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalNotaraColors.current
    val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val brightColor = if (enabled) ext.accentBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val centerMarkColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${if (dbValue > 0) "+" else ""}$dbValue",
            style = NotaraMono.labelSmall,
            color = if (enabled && dbValue != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .width(44.dp)
                .height(124.dp)
                .pointerInput(enabled) {
                    detectTapGestures { offset ->
                        val frac = (1f - (offset.y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                        val db = ((frac * 20f) - 10f).roundToInt().coerceIn(-10, 10)
                        onValueChange(db)
                    }
                }
                .pointerInput(enabled) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = (1f - (change.position.y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                        val db = ((frac * 20f) - 10f).roundToInt().coerceIn(-10, 10)
                        onValueChange(db)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(width = 28.dp, height = 116.dp)) {
                val trackW = 6.dp.toPx()
                val cx = size.width / 2f
                val padY = 8.dp.toPx()
                val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                val centerY = padY + usableH / 2f

                // Zero dB center tick
                drawLine(
                    color = centerMarkColor,
                    start = Offset(2.dp.toPx(), centerY),
                    end = Offset(size.width - 2.dp.toPx(), centerY),
                    strokeWidth = 1.dp.toPx()
                )

                // Background rail
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(cx - trackW / 2f, padY),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                val norm = ((dbValue + 10f) / 20f).coerceIn(0f, 1f)
                val thumbY = padY + (1f - norm) * usableH

                // Active glow fill from center 0dB to thumb
                val topY = minOf(centerY, thumbY)
                val fillH = kotlin.math.abs(thumbY - centerY).coerceAtLeast(2f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(brightColor, activeColor)),
                    topLeft = Offset(cx - trackW / 2f, topY),
                    size = Size(trackW, fillH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Tactile fader knob
                if (enabled) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.28f),
                        radius = 11.dp.toPx(),
                        center = Offset(cx, thumbY)
                    )
                }
                drawCircle(
                    color = brightColor,
                    radius = 6.5.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
        }

        Text(
            text = label,
            style = NotaraMono.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
