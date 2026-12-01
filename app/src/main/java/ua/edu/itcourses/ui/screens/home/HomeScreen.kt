package ua.edu.itcourses.ui.screens.home

import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ua.edu.itcourses.ai.AnalysisReport
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.ui.AppViewModels
import ua.edu.itcourses.ui.CourseProgress
import ua.edu.itcourses.ui.buildCourseProgress
import ua.edu.itcourses.ui.components.ClickableCard
import ua.edu.itcourses.ui.components.CourseBadge
import ua.edu.itcourses.ui.components.RecommendationCard
import ua.edu.itcourses.ui.components.SectionTitle
import ua.edu.itcourses.ui.theme.Indigo
import ua.edu.itcourses.ui.theme.IndigoDark

data class HomeUiState(
    val courses: List<CourseProgress> = emptyList(),
    val report: AnalysisReport = AnalysisReport.EMPTY,
)

class HomeViewModel(repository: LearningRepository) : ViewModel() {
    val state: StateFlow<HomeUiState> =
        combine(repository.observeCourses(), repository.observeAnalysis()) { courses, report ->
            HomeUiState(buildCourseProgress(courses, repository.getAllTopics(), report), report)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

@Composable
fun HomeScreen(
    onCourseClick: (Long) -> Unit,
    onRecommendationAction: (Recommendation) -> Unit,
    onOpenRecommendations: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModels.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { HeaderCard(state) }
        state.report.main?.let { main ->
            item {
                SectionTitle("Порада інтелектуального модуля")
                RecommendationCard(main, onAction = onRecommendationAction)
                if (state.report.recommendations.size > 1) {
                    TextButton(onClick = onOpenRecommendations) {
                        Text("Усі рекомендації (${state.report.recommendations.size}) →")
                    }
                }
            }
        }
        item { SectionTitle("Каталог IT-курсів") }
        items(state.courses, key = { it.course.id }) { progress ->
            CourseRow(progress, onClick = { onCourseClick(progress.course.id) })
        }
    }
}

@Composable
private fun HeaderCard(state: HomeUiState) {
    val report = state.report
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(Indigo, IndigoDark)))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFDE047))
            Spacer(Modifier.width(8.dp))
            Text("Навчайтеся розумніше", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (report.testedTopics == 0) {
                "Оберіть курс, вивчіть тему та пройдіть тест — інтелектуальний модуль підкаже, що робити далі."
            } else {
                "Пройдено тем: ${report.testedTopics} з ${report.totalTopics}. Засвоєно: ${report.masteredTopics}."
            },
            color = Color.White.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (report.totalTopics > 0) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { report.masteredTopics.toFloat() / report.totalTopics },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = Color(0xFFFDE047),
                trackColor = Color.White.copy(alpha = 0.25f),
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun CourseRow(progress: CourseProgress, onClick: () -> Unit) {
    val course = progress.course
    ClickableCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CourseBadge(course.badge, course.color)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(course.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    course.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Color(course.color),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Тем: ${progress.totalTopics} · засвоєно: ${progress.masteredTopics}" +
                        (progress.averageScore?.let { " · середній бал: $it%" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
