package ua.edu.itcourses.ui.screens.quiz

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.ai.TopicFacts
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.data.db.QuestionEntity
import ua.edu.itcourses.ui.AppViewModels
import ua.edu.itcourses.ui.components.RecommendationCard
import ua.edu.itcourses.ui.components.levelColor
import ua.edu.itcourses.ui.theme.LevelHigh
import ua.edu.itcourses.ui.theme.LevelLow

data class QuizResult(
    val correct: Int,
    val total: Int,
    val percent: Int,
    val facts: TopicFacts?,
    val recommendations: List<Recommendation>,
)

data class QuizUiState(
    val topicTitle: String = "",
    val questions: List<QuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    /** Номер питання → обраний варіант. */
    val answers: Map<Int, Int> = emptyMap(),
    val result: QuizResult? = null,
) {
    val current: QuestionEntity? get() = questions.getOrNull(currentIndex)
    val isLast: Boolean get() = currentIndex == questions.lastIndex
}

class QuizViewModel(
    private val repository: LearningRepository,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val topicId: Long = checkNotNull(savedState["topicId"])
    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val topic = repository.getTopic(topicId)
            _state.update {
                it.copy(
                    topicTitle = topic?.title.orEmpty(),
                    questions = repository.getQuestions(topicId).shuffled().map(::shuffleOptions),
                )
            }
        }
    }

    /** Перемішує варіанти відповіді, щоб правильна відповідь не була завжди на тому самому місці. */
    private fun shuffleOptions(q: QuestionEntity): QuestionEntity {
        val order = q.options.indices.shuffled()
        val o = order.map { q.options[it] }
        return q.copy(option1 = o[0], option2 = o[1], option3 = o[2], option4 = o[3], correctIndex = order.indexOf(q.correctIndex))
    }

    fun select(option: Int) = _state.update { it.copy(answers = it.answers + (it.currentIndex to option)) }

    fun next() {
        val s = _state.value
        if (s.isLast) finish() else _state.update { it.copy(currentIndex = it.currentIndex + 1) }
    }

    fun previous() = _state.update { it.copy(currentIndex = (it.currentIndex - 1).coerceAtLeast(0)) }

    /** Підрахунок балів, збереження результату в Room і запуск інтелектуального модуля. */
    private fun finish() {
        viewModelScope.launch {
            val s = _state.value
            val correct = s.questions.indices.count { s.answers[it] == s.questions[it].correctIndex }
            val saved = repository.saveResult(topicId, correct, s.questions.size)
            val report = repository.analyzeTopic(topicId)
            _state.update {
                it.copy(
                    result = QuizResult(
                        correct = correct,
                        total = s.questions.size,
                        percent = saved.scorePercent,
                        facts = report.factsFor(topicId),
                        recommendations = report.recommendations,
                    ),
                )
            }
        }
    }
}

@Composable
fun QuizScreen(
    onRecommendationAction: (Recommendation) -> Unit,
    onBackToTopic: () -> Unit,
    viewModel: QuizViewModel = viewModel(factory = AppViewModels.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val result = state.result
    when {
        result != null -> ResultContent(state, result, onRecommendationAction, onBackToTopic)
        state.current != null -> QuestionContent(state, viewModel::select, viewModel::next, viewModel::previous)
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

@Composable
private fun QuestionContent(
    state: QuizUiState,
    onSelect: (Int) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val question = state.current ?: return
    val selected = state.answers[state.currentIndex]
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(state.topicTitle, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Питання ${state.currentIndex + 1} з ${state.questions.size}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (state.currentIndex + 1f) / state.questions.size },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(24.dp))
        Text(question.text, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(20.dp))
        question.options.forEachIndexed { index, option ->
            OptionItem(
                letter = "АБВГ"[index].toString(),
                text = option,
                selected = selected == index,
                onClick = { onSelect(index) },
            )
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.currentIndex > 0) {
                OutlinedButton(onClick = onPrevious, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("Назад")
                }
            }
            Button(
                onClick = onNext,
                enabled = selected != null,
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Text(if (state.isLast) "Завершити тест" else "Далі")
            }
        }
    }
}

@Composable
private fun OptionItem(letter: String, text: String, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface)
            .border(
                BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outline),
                MaterialTheme.shapes.medium,
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (selected) primary else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letter,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ResultContent(
    state: QuizUiState,
    result: QuizResult,
    onRecommendationAction: (Recommendation) -> Unit,
    onBackToTopic: () -> Unit,
) {
    val color = levelColor(result.facts?.level)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Тест завершено", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { result.percent / 100f },
                        modifier = Modifier.size(140.dp),
                        color = color,
                        strokeWidth = 12.dp,
                        trackColor = color.copy(alpha = 0.15f),
                    )
                    Text("${result.percent}%", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = color)
                }
                Spacer(Modifier.height(12.dp))
                Text("Правильних відповідей: ${result.correct} з ${result.total}", style = MaterialTheme.typography.bodyLarge)
                result.facts?.let {
                    Text(
                        "Рівень засвоєння: ${it.level.label} · спроба № ${it.attempts}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item { Text("Рекомендація інтелектуального модуля", style = MaterialTheme.typography.titleMedium) }
        result.recommendations.forEach { rec ->
            item(key = rec.ruleId) {
                RecommendationCard(rec, onAction = onRecommendationAction, showTopicTitle = false)
            }
        }
        item { Text("Перевірка відповідей", style = MaterialTheme.typography.titleMedium) }
        itemsIndexed(state.questions) { index, q ->
            val ok = state.answers[index] == q.correctIndex
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp),
            ) {
                Text("${index + 1}. ${q.text}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    (if (ok) "✓ " else "✗ ") + "Правильна відповідь: ${q.options[q.correctIndex]}",
                    color = if (ok) LevelHigh else LevelLow,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        item {
            OutlinedButton(onClick = onBackToTopic, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Повернутися до теми")
            }
        }
    }
}
