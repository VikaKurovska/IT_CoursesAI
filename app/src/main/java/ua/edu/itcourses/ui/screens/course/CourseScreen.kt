package ua.edu.itcourses.ui.screens.course

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import ua.edu.itcourses.ui.components.ClickableCard
import ua.edu.itcourses.ui.components.CourseBadge
import ua.edu.itcourses.ui.components.RecommendationCard
import ua.edu.itcourses.ui.components.ScoreChip
import ua.edu.itcourses.ui.components.SectionTitle
import ua.edu.itcourses.ui.components.levelColor

data class TopicRow(val topic: TopicEntity, val facts: TopicFacts?)

data class CourseUiState(
    val course: CourseEntity? = null,
    val topics: List<TopicRow> = emptyList(),
    val recommendations: List<Recommendation> = emptyList(),
)

class CourseViewModel(repository: LearningRepository, savedState: SavedStateHandle) : ViewModel() {
    private val courseId: Long = checkNotNull(savedState["courseId"])

    val state: StateFlow<CourseUiState> = repository.observeAnalysis().map { report ->
        CourseUiState(
            course = repository.getCourse(courseId),
            topics = repository.getTopics(courseId).map { TopicRow(it, report.factsFor(it.id)) },
            recommendations = report.recommendations.filter { it.courseId == courseId },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseUiState())
}

@Composable
fun CourseScreen(
    onTopicClick: (Long) -> Unit,
    onRecommendationAction: (Recommendation) -> Unit,
    viewModel: CourseViewModel = viewModel(factory = AppViewModels.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val course = state.course ?: return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CourseBadge(course.badge, course.color, size = 64)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(course.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${state.topics.size} теми · тест після кожної теми",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(course.description, style = MaterialTheme.typography.bodyLarge)
            SectionTitle("Навчальні теми", Modifier.padding(top = 8.dp))
        }
        items(state.topics, key = { it.topic.id }) { row ->
            TopicItem(row, Color(course.color), onClick = { onTopicClick(row.topic.id) })
        }
        if (state.recommendations.isNotEmpty()) {
            item { SectionTitle("Рекомендації по курсу") }
            items(state.recommendations, key = { it.topicId.toString() + it.ruleId }) { rec ->
                RecommendationCard(rec, onAction = onRecommendationAction)
            }
        }
    }
}

@Composable
private fun TopicItem(row: TopicRow, courseColor: Color, onClick: () -> Unit) {
    val facts = row.facts
    ClickableCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(courseColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("${row.topic.orderIndex}", color = courseColor, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(row.topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    facts?.let { "Рівень: ${it.level.label} · спроб: ${it.attempts}" } ?: "Тест ще не пройдено",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (facts == null) MaterialTheme.colorScheme.onSurfaceVariant else levelColor(facts.level),
                )
            }
            ScoreChip(facts?.lastScore, facts?.level)
        }
    }
}
