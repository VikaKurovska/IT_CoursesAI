package ua.edu.itcourses.data

import ua.edu.itcourses.data.db.TestResultEntity

/**
 * Демонстраційні набори результатів тестування.
 * Дозволяють показати роботу інтелектуального модуля на різних профілях студентів
 * без ручного проходження десятків тестів.
 */
enum class DemoScenario(val title: String, val description: String) {
    STRUGGLING(
        "Студент з труднощами",
        "Серія невдач з Kotlin та низький результат з Python",
    ),
    AVERAGE(
        "Середній рівень",
        "Результати 60–80% — система радить практику",
    ),
    STRONG(
        "Сильний студент",
        "Високі результати, завершений курс Kotlin",
    ),
    ALL_RULES(
        "Усі правила",
        "Комплексний набір, на якому спрацьовують усі 7 правил",
    ),
}

object DemoData {
    private const val QUESTIONS = 5

    /** Історія спроб: id теми → результати (кількість правильних відповідей з 5) у хронологічному порядку. */
    private fun history(scenario: DemoScenario): Map<Long, List<Int>> = when (scenario) {
        DemoScenario.STRUGGLING -> mapOf(
            101L to listOf(2, 1, 2),     // Kotlin, тема 1: 40%, 20%, 40% → серія невдач
            201L to listOf(2),           // Python, тема 1: 40%
            401L to listOf(1, 3),        // SQL, тема 1: 20% → 60%
        )
        DemoScenario.AVERAGE -> mapOf(
            101L to listOf(3, 4),        // 60% → 80%
            301L to listOf(3),           // Java: 60%
            401L to listOf(4),           // SQL: 80%
            501L to listOf(2, 3),        // HTML: 40% → 60%
        )
        DemoScenario.STRONG -> mapOf(
            101L to listOf(5),
            102L to listOf(4, 5),
            103L to listOf(5),           // Kotlin завершено
            301L to listOf(5),           // Java: перехід до теми 2
            601L to listOf(2, 5),        // QA: 40% → 100%
        )
        DemoScenario.ALL_RULES -> mapOf(
            101L to listOf(1, 2, 1),     // R1 — серія невдач
            201L to listOf(2),           // R2 — низький результат
            301L to listOf(4),           // R3 — середній результат
            501L to listOf(5),
            502L to listOf(5),
            503L to listOf(5),           // R4 — курс HTML/CSS завершено
            401L to listOf(5),           // R5 — наступна тема
            601L to listOf(1, 4),        // R6 — зростання + R3
            602L to listOf(5, 2),        // R7 — падіння + R2
        )
    }

    fun resultsFor(scenario: DemoScenario, now: Long = System.currentTimeMillis()): List<TestResultEntity> {
        val all = history(scenario).entries.flatMap { (topicId, scores) ->
            scores.map { correct -> topicId to correct }
        }
        // Розносимо спроби в часі: кожна наступна на 10 хвилин пізніше
        return all.mapIndexed { index, (topicId, correct) ->
            TestResultEntity(
                topicId = topicId,
                correctAnswers = correct,
                totalQuestions = QUESTIONS,
                scorePercent = correct * 100 / QUESTIONS,
                timestamp = now - (all.size - index) * 10 * 60_000L,
            )
        }
    }
}
