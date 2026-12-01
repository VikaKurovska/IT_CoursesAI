package ua.edu.itcourses.ui.screens.topic

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.ai.TopicFacts
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.data.db.CourseEntity
import ua.edu.itcourses.data.db.TopicEntity
import ua.edu.itcourses.ui.AppViewModels
import ua.edu.itcourses.ui.components.RecommendationCard
import ua.edu.itcourses.ui.components.ScoreChip
import ua.edu.itcourses.ui.theme.LevelLow
import ua.edu.itcourses.ui.theme.LevelMedium

/** Який розділ теми виділити (за рекомендацією модуля). */
enum class TopicFocus { NONE, BASICS, PRACTICE }

data class TopicUiState(
    val topic: TopicEntity? = null,
    val course: CourseEntity? = null,
    val facts: TopicFacts? = null,
    val recommendations: List<Recommendation> = emptyList(),
)

class TopicViewModel(repository: LearningRepository, savedState: SavedStateHandle) : ViewModel() {
    private val topicId: Long = checkNotNull(savedState["topicId"])
    val focus: TopicFocus = savedState.get<String>("focus")
        ?.let { runCatching { TopicFocus.valueOf(it) }.getOrNull() }
        ?: TopicFocus.NONE

    val state: StateFlow<TopicUiState> = repository.observeAnalysis().map { report ->
        val topic = repository.getTopic(topicId)
        TopicUiState(
            topic = topic,
            course = topic?.let { repository.getCourse(it.courseId) },
            facts = report.factsFor(topicId),
            recommendations = report.forTopic(topicId),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TopicUiState())
}

@Composable
fun TopicScreen(
    onStartQuiz: (Long) -> Unit,
    onRecommendationAction: (Recommendation) -> Unit,
    viewModel: TopicViewModel = viewModel(factory = AppViewModels.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val topic = state.topic ?: return
    val focus = viewModel.focus
    val tasks = topic.practiceTasks.split("\n").filter { it.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "${state.course?.title.orEmpty()} · Тема ${topic.orderIndex}",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(topic.title, style = MaterialTheme.typography.headlineSmall)
            state.facts?.let { f ->
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Останній результат: ",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ScoreChip(f.lastScore, f.level)
                    Spacer(Modifier.width(8.dp))
                    Text("спроб: ${f.attempts}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Розділ, на який вказала рекомендація, показуємо першим і виділяємо рамкою
        when (focus) {
            TopicFocus.BASICS -> item { BasicsCard(topic.basics, highlighted = true) }
            TopicFocus.PRACTICE -> item { PracticeCard(tasks, highlighted = true) }
            TopicFocus.NONE -> Unit
        }

        item { MaterialCard(topic.material) }
        if (focus != TopicFocus.BASICS) item { BasicsCard(topic.basics, highlighted = false) }
        if (focus != TopicFocus.PRACTICE) item { PracticeCard(tasks, highlighted = false) }

        if (state.recommendations.isNotEmpty()) {
            item { Text("Рекомендації за вашими результатами", style = MaterialTheme.typography.titleMedium) }
            state.recommendations.forEach { rec ->
                item(key = rec.ruleId) {
                    RecommendationCard(rec, onAction = onRecommendationAction, showTopicTitle = false)
                }
            }
        }

        item {
            Button(
                onClick = { onStartQuiz(topic.id) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (state.facts == null) "Пройти тест" else "Пройти тест ще раз")
            }
        }
    }
}

@Composable
private fun MaterialCard(material: String) {
    InfoCard(title = "Навчальний матеріал", accent = MaterialTheme.colorScheme.primary, highlighted = false) {
        material.split("\n\n").forEach { paragraph ->
            Text(paragraph, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 10.dp))
        }
    }
}

@Composable
private fun BasicsCard(basics: String, highlighted: Boolean) {
    InfoCard(title = "Основи теми", accent = LevelLow, highlighted = highlighted) {
        Text(basics, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PracticeCard(tasks: List<String>, highlighted: Boolean) {
    InfoCard(title = "Практичні завдання", accent = LevelMedium, highlighted = highlighted) {
        tasks.forEachIndexed { index, task ->
            Row(Modifier.padding(bottom = 8.dp)) {
                Text("${index + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                Text(task, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    accent: Color,
    highlighted: Boolean,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) accent.copy(alpha = 0.06f).compositeOver(Color.White) else MaterialTheme.colorScheme.surface,
        ),
        border = if (highlighted) BorderStroke(2.dp, accent) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 0.dp else 1.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            if (highlighted) {
                Text(
                    "Рекомендовано інтелектуальним модулем",
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent,
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
