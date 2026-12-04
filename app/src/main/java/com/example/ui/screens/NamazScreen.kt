package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.PrayerKey
import com.example.data.PrayerTimeEntity
import com.example.ui.components.MinimalCard
import com.example.ui.components.TimePickerModal
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.viewmodel.DailyPlusUiState

@Composable
fun NamazScreen(
    uiState: DailyPlusUiState,
    nowMillis: Long,
    onUpdatePrayerTime: (prayerKey: String, timeMinutes: Int, notifyEnabled: Boolean) -> Unit,
    onTogglePrayerPrayed: (dateKey: String, prayerKey: String, prayed: Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val settings = uiState.settings
    val todayKey = DateTimeUtils.todayDateKey(nowMillis)
    val nowSeconds = DateTimeUtils.secondsOfDay(nowMillis)
    val nowMinutes = nowSeconds / 60

    val prayerMap = remember(uiState.prayerTimes) {
        uiState.prayerTimes.associateBy { it.prayerKey }
    }
    val orderedPrayers = remember(prayerMap) {
        PrayerKey.entries.map { key ->
            prayerMap[key.name] ?: PrayerTimeEntity(key.name, key.defaultMinutes, true, key.order)
        }
    }

    val prayedLookup = remember(uiState.prayerLogs) {
        uiState.prayerLogs.filter { it.prayed }.map { "${it.dateKey}:${it.prayerKey}" }.toSet()
    }

    val prayedTodayCount = orderedPrayers.count { "${todayKey}:${it.prayerKey}" in prayedLookup }
    val progress by animateFloatAsState(
        targetValue = prayedTodayCount / 5f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
        label = "prayer_progress"
    )

    val nextPrayer = orderedPrayers.firstOrNull { it.timeMinutes > nowMinutes } ?: orderedPrayers.first()
    val secondsUntilNext = if (nextPrayer.timeMinutes > nowMinutes) {
        nextPrayer.timeMinutes * 60 - nowSeconds
    } else {
        (24 * 3600 - nowSeconds) + nextPrayer.timeMinutes * 60
    }

    val weekSlots = remember(settings.weekStartDay, todayKey) {
        DateTimeUtils.currentWeekSlots(settings.weekStartDay, nowMillis)
    }
    val weeklyTotal = weekSlots.sumOf { slot ->
        orderedPrayers.count { "${slot.dateKey}:${it.prayerKey}" in prayedLookup }
    }

    var editingPrayer by remember { mutableStateOf<PrayerTimeEntity?>(null) }

    editingPrayer?.let { target ->
        TimePickerModal(
            title = "${strings.editPrayerTime} • ${strings.prayerLabel(target.prayerKey)}",
            initialMinutes = target.timeMinutes,
            is24Hour = settings.is24Hour,
            onDismiss = { editingPrayer = null },
            onConfirm = { newMinutes ->
                onUpdatePrayerTime(target.prayerKey, newMinutes, target.notifyEnabled)
                editingPrayer = null
            }
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Card
        item(key = "namaz_hero") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("namaz_hero_card"),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.18f), Color.Transparent),
                                    center = Offset(size.width * 0.12f, size.height * 0.15f),
                                    radius = size.width * 0.7f
                                )
                            )
                        }
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.nextPrayer.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = strings.prayerLabel(nextPrayer.prayerKey),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${DateTimeUtils.formatMinutes(nextPrayer.timeMinutes, settings.is24Hour, settings.language)} • ${strings.startsIn} ${DateTimeUtils.formatCountdown(secondsUntilNext, settings.language)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = DateTimeUtils.localizeDigits("$prayedTodayCount/5", settings.language),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.prayed,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        // Section Label
        item(key = "prayer_list_header") {
            Text(
                text = strings.prayerSchedule,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 5 Prayer Cards
        items(orderedPrayers, key = { it.prayerKey }) { prayer ->
            val isPrayed = "${todayKey}:${prayer.prayerKey}" in prayedLookup
            val isNext = nextPrayer.prayerKey == prayer.prayerKey
            val icon = prayerIconFor(prayer.prayerKey)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prayer_card_${prayer.prayerKey.lowercase()}"),
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isNext) 1.5.dp else 1.dp,
                    color = if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isPrayed || isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isPrayed || isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { editingPrayer = prayer }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = strings.prayerLabel(prayer.prayerKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = DateTimeUtils.formatMinutes(prayer.timeMinutes, settings.is24Hour, settings.language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = strings.editPrayerTime,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    // Per-prayer notification toggle
                    IconButton(
                        onClick = {
                            onUpdatePrayerTime(prayer.prayerKey, prayer.timeMinutes, !prayer.notifyEnabled)
                        },
                        modifier = Modifier.testTag("prayer_alert_btn_${prayer.prayerKey.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (prayer.notifyEnabled && settings.notifyPrayers) {
                                Icons.Default.NotificationsActive
                            } else {
                                Icons.Default.NotificationsOff
                            },
                            contentDescription = if (prayer.notifyEnabled) strings.alertOn else strings.alertOff,
                            tint = if (prayer.notifyEnabled && settings.notifyPrayers) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Mark prayed toggle pill
                    Surface(
                        onClick = { onTogglePrayerPrayed(todayKey, prayer.prayerKey, !isPrayed) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPrayed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("prayer_toggle_${prayer.prayerKey.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isPrayed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = strings.prayed,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (isPrayed) strings.prayed else strings.markPrayed,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPrayed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Weekly Prayer Tracker Matrix
        item(key = "weekly_prayer_tracker") {
            Spacer(Modifier.height(4.dp))
            MinimalCard(modifier = Modifier.testTag("weekly_prayer_tracker_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.weeklyPrayerTracker,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = DateTimeUtils.localizeDigits("$weeklyTotal ${strings.ofPrayers}", settings.language),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Day Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(66.dp))
                    weekSlots.forEach { slot ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = slot.shortLabel(settings.language).take(3),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (slot.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = DateTimeUtils.localizeDigits(slot.dayOfMonth.toString(), settings.language),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = if (slot.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Rows per prayer
                orderedPrayers.forEach { prayer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.prayerLabel(prayer.prayerKey),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(66.dp)
                        )
                        weekSlots.forEach { slot ->
                            val done = "${slot.dateKey}:${prayer.prayerKey}" in prayedLookup
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clickable {
                                        onTogglePrayerPrayed(slot.dateKey, prayer.prayerKey, !done)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                done -> MaterialTheme.colorScheme.primary
                                                slot.isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                            }
                                        )
                                        .then(
                                            if (slot.isToday && !done) {
                                                Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun prayerIconFor(key: String): ImageVector = when (key) {
    PrayerKey.FAJR.name -> Icons.Default.WbTwilight
    PrayerKey.DHUHR.name -> Icons.Default.WbSunny
    PrayerKey.ASR.name -> Icons.Default.WbSunny
    PrayerKey.MAGHRIB.name -> Icons.Default.NightsStay
    PrayerKey.ISHA.name -> Icons.Default.Bedtime
    else -> Icons.Default.WbSunny
}
