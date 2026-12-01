package ua.edu.itcourses.ui.screens.recommendations

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.edu.itcourses.ai.AnalysisReport
import ua.edu.itcourses.ai.KnowledgeBase
import ua.edu.itcourses.ai.ProductionRule
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.ai.RuleGroup
import ua.edu.itcourses.data.DemoData
import ua.edu.itcourses.data.DemoScenario
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.ui.AppViewModels
import ua.edu.itcourses.ui.components.EmptyState
import ua.edu.itcourses.ui.components.RecommendationCard
import ua.edu.itcourses.ui.theme.Indigo

class RecommendationsViewModel(private val repository: LearningRepository) : ViewModel() {
    val report: StateFlow<AnalysisReport> = repository.observeAnalysis()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisReport.EMPTY)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Замінює всі результати на демонстраційний набір. */
    fun loadScenario(scenario: DemoScenario) {
        viewModelScope.launch {
            repository.clearResults()
            repository.insertResults(DemoData.resultsFor(scenario))
            _message.value = "Завантажено сценарій «${scenario.title}»"
        }
    }

    fun clear() {
        viewModelScope.launch {
            repository.clearResults()
            _message.value = "Усі результати видалено"
        }
    }
}

@Composable
fun RecommendationsScreen(
    onRecommendationAction: (Recommendation) -> Unit,
    viewModel: RecommendationsViewModel = viewModel(factory = AppViewModels.Factory),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Рекомендації", "База знань", "Демо")

    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(title) })
            }
        }
        when (tab) {
            0 -> RecommendationsTab(report, onRecommendationAction)
            1 -> KnowledgeBaseTab()
            else -> DemoTab(
                message = message,
                onScenario = { viewModel.loadScenario(it); tab = 0 },
                onClear = viewModel::clear,
            )
        }
    }
}

@Composable
private fun RecommendationsTab(report: AnalysisReport, onAction: (Recommendation) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Інтелектуальний модуль",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "Проаналізовано тем: ${report.testedTopics}. Сформовано рекомендацій: " +
                            "${report.recommendations.size}. Рекомендації впорядковано за пріоритетом правил.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (report.recommendations.isEmpty()) {
            item {
                EmptyState(
                    "Немає даних для аналізу",
                    "Пройдіть тест з будь-якої теми або оберіть демо-сценарій на вкладці «Демо».",
                )
            }
        }
        items(report.recommendations, key = { it.topicId.toString() + it.ruleId }) { rec ->
            RecommendationCard(rec, onAction = onAction)
        }
    }
}

@Composable
private fun KnowledgeBaseTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "Продукційні правила виду «ЯКЩО – ТО». Серед основних правил для теми спрацьовує одне — " +
                    "з найвищим пріоритетом; додаткові правила спрацьовують разом з основним.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(KnowledgeBase.rules, key = { it.id }) { RuleCard(it) }
    }
}

@Composable
private fun RuleCard(rule: ProductionRule) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Indigo)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) { Text(rule.id, color = Color.White, fontWeight = FontWeight.Bold) }
                Spacer(Modifier.width(10.dp))
                Text(rule.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "пріоритет ${rule.priority}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("ЯКЩО ${rule.condition}", style = MaterialTheme.typography.bodyMedium)
            Text("ТО ${rule.action}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                if (rule.group == RuleGroup.MAIN) "Основне правило" else "Додаткове правило",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DemoTab(message: String?, onScenario: (DemoScenario) -> Unit, onClear: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Демонстрація роботи модуля", style = MaterialTheme.typography.titleMedium)
            Text(
                "Оберіть профіль студента — у базу буде записано відповідний набір результатів тестування, " +
                    "а модуль одразу сформує рекомендації.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            message?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
        items(DemoScenario.entries) { scenario ->
            Card(
                onClick = { onScenario(scenario) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(Modifier.padding(16.dp).fillMaxWidth()) {
                    Text(scenario.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        scenario.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Очистити всі результати")
            }
        }
    }
}
