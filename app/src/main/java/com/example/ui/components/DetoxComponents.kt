package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AVATAR_OPTIONS
import com.example.data.model.QuestCategory
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldPrimary

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    isLeader: Boolean = false
) {
    val option = AVATAR_OPTIONS.firstOrNull { it.id == avatarId } ?: AVATAR_OPTIONS.first()
    val colors = when (option.id) {
        "emerald_fox" -> listOf(EmeraldPrimary, Color(0xFF047857))
        "purple_owl" -> listOf(ElectricPurple, Color(0xFF5B21B6))
        "cyber_monk" -> listOf(EmeraldPrimary, ElectricPurple)
        "zen_wolf" -> listOf(Color(0xFF06B6D4), EmeraldPrimary)
        "neon_hawk" -> listOf(Color(0xFFEC4899), ElectricPurple)
        else -> listOf(AmberWarning, EmeraldPrimary)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .border(
                width = if (isLeader) 2.5.dp else 1.dp,
                color = if (isLeader) AmberWarning else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = option.badgeTag,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

fun questCategoryIcon(categoryRaw: String): ImageVector {
    val cat = enumValues<QuestCategory>().firstOrNull { it.name == categoryRaw } ?: QuestCategory.STUDY
    return when (cat) {
        QuestCategory.STUDY -> Icons.Filled.School
        QuestCategory.EXERCISE -> Icons.Filled.FitnessCenter
        QuestCategory.READING -> Icons.Filled.MenuBook
        QuestCategory.MEDITATION -> Icons.Filled.SelfImprovement
        QuestCategory.OUTDOOR_WALK -> Icons.Filled.Park
        QuestCategory.SCREEN_FREE_SLEEP -> Icons.Filled.Nightlight
    }
}

@Composable
fun DetoxCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, accentColor)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun ScreenTimeProgressGauge(
    todayMinutes: Long,
    limitMinutes: Long = 120L,
    modifier: Modifier = Modifier
) {
    val ratio = (todayMinutes.toFloat() / limitMinutes.toFloat()).coerceIn(0f, 1.2f)
    val animatedSweep by animateFloatAsState(
        targetValue = (ratio.coerceAtMost(1f)) * 270f,
        animationSpec = tween(700),
        label = "gauge_sweep"
    )
    val exceeded = todayMinutes > limitMinutes
    val ringColor = when {
        exceeded -> CoralDanger
        todayMinutes >= 90L -> AmberWarning
        else -> EmeraldPrimary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(152.dp)) {
            val strokeWidth = 14.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(ringColor, ElectricPurple, ringColor)
                ),
                startAngle = 135f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val hrs = todayMinutes / 60
            val mins = todayMinutes % 60
            Text(
                text = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m",
                style = MaterialTheme.typography.headlineLarge,
                color = if (exceeded) CoralDanger else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/ 2h 00m",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyScreenTimeChart(
    weeklyMinutes: List<Long>,
    baselineMinutes: Long,
    modifier: Modifier = Modifier
) {
    val days = listOf("D-6", "D-5", "D-4", "D-3", "D-2", "Yest", "Today")
    val safeValues = if (weeklyMinutes.size == 7) weeklyMinutes else {
        List(7) { idx -> weeklyMinutes.getOrElse(idx) { 0L } }
    }
    val maxVal = (maxOf(safeValues.maxOrNull() ?: 120L, baselineMinutes, 140L)).toFloat()
    val emerald = MaterialTheme.colorScheme.primary
    val purple = MaterialTheme.colorScheme.secondary
    val danger = CoralDanger
    val lineColor = AmberWarning.copy(alpha = 0.85f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 4.dp)
        ) {
            val barCount = 7
            val slotWidth = size.width / barCount
            val barWidth = slotWidth * 0.48f

            // 120m limit dashed guide
            val limitY = size.height * (1f - (120f / maxVal).coerceIn(0f, 1f))
            drawLine(
                color = emerald.copy(alpha = 0.45f),
                start = Offset(0f, limitY),
                end = Offset(size.width, limitY),
                strokeWidth = 2.dp.toPx()
            )

            // Baseline reference line
            val baseY = size.height * (1f - (baselineMinutes.toFloat() / maxVal).coerceIn(0f, 1f))
            drawLine(
                color = lineColor,
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 2.dp.toPx()
            )

            safeValues.forEachIndexed { index, mins ->
                val frac = (mins.toFloat() / maxVal).coerceIn(0.04f, 1f)
                val barHeight = size.height * frac
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                val barColor = if (mins > 120L) danger else if (index == 6) emerald else purple

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            days.forEachIndexed { idx, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${safeValues[idx]}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun LeaderCrownPill(label: String = "Leader") {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = AmberWarning.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Squad Leader Crown",
                tint = AmberWarning,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AmberWarning,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
