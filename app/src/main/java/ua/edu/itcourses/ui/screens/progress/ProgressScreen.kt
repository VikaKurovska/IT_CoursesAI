package ua.edu.itcourses.ui.screens.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ua.edu.itcourses.ai.AnalysisReport
import ua.edu.itcourses.ai.PerformanceLevel
import ua.edu.itcourses.ai.RuleConfig
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.ui.AppViewModels
import ua.edu.itcourses.ui.CourseProgress
import ua.edu.itcourses.ui.buildCourseProgress
import ua.edu.itcourses.ui.components.CourseBadge
import ua.edu.itcourses.ui.components.EmptyState
import ua.edu.itcourses.ui.components.ScoreChip
import ua.edu.itcourses.ui.components.SectionTitle
import ua.edu.itcourses.ui.components.StatCard
import ua.edu.itcourses.ui.components.levelColor
import ua.edu.itcourses.ui.theme.LevelHigh
import ua.edu.itcourses.ui.theme.LevelLow

data class HistoryItem(
    val courseTitle: String,
    val topicTitle: String,
    val score: Int,
    val level: PerformanceLevel,
    val timestamp: Long,
)

data class ProgressUiState(
    val report: AnalysisReport = AnalysisReport.EMPTY,
    val courses: List<CourseProgress> = emptyList(),
    /** Історія від найновішої спроби до найстарішої. */
    val history: List<HistoryItem> = emptyList(),
)

class ProgressViewModel(repository: LearningRepository) : ViewModel() {
    private val config = RuleConfig()

    val state: StateFlow<ProgressUiState> = combine(
        repository.observeCourses(),
        repository.observeResults(),
        repository.observeAnalysis(),
    ) { courses, results, report ->
        val topics = repository.getAllTopics()
        val topicById = topics.associateBy { it.id }
        val courseById = courses.associateBy { it.id }
        ProgressUiState(
            report = report,
            courses = buildCourseProgress(courses, topics, report),
            history = results.asReversed().mapNotNull { r ->
                val topic = topicById[r.topicId] ?: return@mapNotNull null
                HistoryItem(
                    courseTitle = courseById[topic.courseId]?.title.orEmpty(),
                    topicTitle = topic.title,
                    score = r.scorePercent,
                    level = config.levelOf(r.scorePercent),
                    timestamp = r.timestamp,
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState())
}

@Composable
fun ProgressScreen(viewModel: ProgressViewModel = viewModel(factory = AppViewModels.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val report = state.report
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Мій прогрес", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Тестів пройдено", "${state.history.size}", Modifier.weight(1f))
                StatCard("Середній бал", "${report.averageScore}%", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Засвоєно тем", "${report.masteredTopics}/${report.totalTopics}", Modifier.weight(1f), LevelHigh)
                StatCard("Проблемних тем", "${report.weakTopics}", Modifier.weight(1f), LevelLow)
            }
        }

        if (state.history.isEmpty()) {
            item {
                EmptyState(
                    "Результатів поки немає",
                    "Пройдіть тест з будь-якої теми або завантажте демо-сценарій на екрані «Поради».",
                )
            }
            return@LazyColumn
        }

        item {
            SectionTitle("Останні результати")
            ScoreChart(state.history.take(12).asReversed())
        }

        item { SectionTitle("Прогрес по курсах") }
        items(state.courses, key = { it.course.id }) { CourseProgressRow(it) }

        item { SectionTitle("Історія тестування") }
        items(state.history.take(30)) { HistoryRow(it) }
    }
}

/** Стовпчикова діаграма результатів з лініями порогів 60% та 80%. */
@Composable
private fun ScoreChart(items: List<HistoryItem>) {
    val config = RuleConfig()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                val barSlot = size.width / items.size
                val barWidth = barSlot * 0.6f
                listOf(config.lowThreshold, config.highThreshold).forEach { threshold ->
                    val y = size.height * (1 - threshold / 100f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
                    )
                }
                items.forEachIndexed { i, item ->
                    val h = size.height * (item.score.coerceAtLeast(3) / 100f)
                    drawRoundRect(
                        color = levelColor(item.level),
                        topLeft = Offset(i * barSlot + (barSlot - barWidth) / 2, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Пунктирні лінії — пороги ${config.lowThreshold}% і ${config.highThreshold}% продукційних правил",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CourseProgressRow(progress: CourseProgress) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            CourseBadge(progress.course.badge, progress.course.color, size = 40)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(progress.course.title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Color(progress.course.color),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
                Text(
                    "Засвоєно ${progress.masteredTopics} з ${progress.totalTopics} · протестовано ${progress.testedTopics}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            ScoreChip(progress.averageScore, progress.averageScore?.let { RuleConfig().levelOf(it) })
        }
    }
}

private val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("uk"))

@Composable
private fun HistoryRow(item: HistoryItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${item.courseTitle}: ${item.topicTitle}", style = MaterialTheme.typography.bodyLarge)
            Text(
                dateFormat.format(Date(item.timestamp)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ScoreChip(item.score, item.level)
    }
}
