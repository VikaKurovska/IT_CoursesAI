package ua.edu.itcourses.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.edu.itcourses.ai.PerformanceLevel
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.ai.RecommendationType
import ua.edu.itcourses.ui.theme.LevelHigh
import ua.edu.itcourses.ui.theme.LevelLow
import ua.edu.itcourses.ui.theme.LevelMedium
import ua.edu.itcourses.ui.theme.LevelNone

fun levelColor(level: PerformanceLevel?): Color = when (level) {
    PerformanceLevel.LOW -> LevelLow
    PerformanceLevel.MEDIUM -> LevelMedium
    PerformanceLevel.HIGH -> LevelHigh
    null -> LevelNone
}

fun RecommendationType.color(): Color = when (this) {
    RecommendationType.BACK_TO_BASICS -> Color(0xFFB91C1C)
    RecommendationType.REVIEW_MATERIAL -> LevelLow
    RecommendationType.PRACTICE -> LevelMedium
    RecommendationType.NEXT_TOPIC -> Color(0xFF2563EB)
    RecommendationType.COURSE_COMPLETED -> LevelHigh
    RecommendationType.PROGRESS -> Color(0xFF0D9488)
    RecommendationType.DECLINE -> Color(0xFF9333EA)
}

fun RecommendationType.icon(): ImageVector = when (this) {
    RecommendationType.BACK_TO_BASICS -> Icons.Filled.Refresh
    RecommendationType.REVIEW_MATERIAL -> Icons.Filled.Info
    RecommendationType.PRACTICE -> Icons.Filled.Build
    RecommendationType.NEXT_TOPIC -> Icons.AutoMirrored.Filled.ArrowForward
    RecommendationType.COURSE_COMPLETED -> Icons.Filled.Star
    RecommendationType.PROGRESS -> Icons.Filled.ThumbUp
    RecommendationType.DECLINE -> Icons.Filled.Warning
}

fun RecommendationType.actionLabel(): String? = when (this) {
    RecommendationType.BACK_TO_BASICS -> "Відкрити основи теми"
    RecommendationType.REVIEW_MATERIAL -> "Повторити матеріал"
    RecommendationType.PRACTICE -> "До практичних завдань"
    RecommendationType.NEXT_TOPIC -> "Наступна тема"
    RecommendationType.COURSE_COMPLETED -> "Обрати новий курс"
    RecommendationType.DECLINE -> "Освіжити матеріал"
    RecommendationType.PROGRESS -> null
}

/** Кольоровий значок курсу з короткою абревіатурою. */
@Composable
fun CourseBadge(text: String, color: Long, size: Int = 48) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(color)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = if (text.length > 2) (size / 3.6).sp else (size / 2.8).sp,
        )
    }
}

/** Мітка з результатом у відсотках. */
@Composable
fun ScoreChip(score: Int?, level: PerformanceLevel?) {
    val color = levelColor(level)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = score?.let { "$it%" } ?: "—",
            color = color,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, accent: Color = MaterialTheme.colorScheme.primary) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(top = 8.dp, bottom = 8.dp),
    )
}

/**
 * Картка рекомендації інтелектуального модуля.
 * Кнопка «Чому?» розкриває пояснення: факти, правило та конфліктну множину.
 */
@Composable
fun RecommendationCard(
    recommendation: Recommendation,
    onAction: ((Recommendation) -> Unit)?,
    modifier: Modifier = Modifier,
    showTopicTitle: Boolean = true,
) {
    val type = recommendation.type
    val accent = type.color()
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.25f), MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(type.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(type.label, style = MaterialTheme.typography.titleMedium, color = accent)
                    if (showTopicTitle) {
                        Text(
                            recommendation.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ScoreChip(recommendation.createdFrom.lastScore, recommendation.createdFrom.level)
            }
            Spacer(Modifier.height(10.dp))
            Text(recommendation.message, style = MaterialTheme.typography.bodyMedium)

            AnimatedVisibility(expanded) {
                Column(
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                ) {
                    val f = recommendation.createdFrom
                    Text("Правило ${recommendation.ruleId}: ${recommendation.explanation}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Факти: спроб — ${f.attempts}, середній — ${f.averageScore}%, найкращий — ${f.bestScore}%, " +
                            "низьких поспіль — ${f.lowStreak}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Конфліктна множина: ${recommendation.conflictSet.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Сховати" else "Чому?")
                }
                val label = type.actionLabel()
                if (onAction != null && label != null) {
                    TextButton(onClick = { onAction(recommendation) }) {
                        Text(label, color = accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Порожній стан списку. */
@Composable
fun EmptyState(title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Клікабельний рядок-картка. */
@Composable
fun ClickableCard(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        content()
    }
}
