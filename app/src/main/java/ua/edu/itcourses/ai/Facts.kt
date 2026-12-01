package ua.edu.itcourses.ai

/**
 * Опис теми, потрібний інтелектуальному модулю.
 * Модуль не залежить від Room чи Android — він отримує лише прості дані.
 */
data class TopicInfo(
    val topicId: Long,
    val courseId: Long,
    val courseTitle: String,
    val title: String,
    val orderIndex: Int,
    val nextTopicId: Long?,
    val nextTopicTitle: String?,
) {
    val isLastInCourse: Boolean get() = nextTopicId == null
}

/** Одна спроба проходження тесту. */
data class Attempt(
    val topicId: Long,
    val scorePercent: Int,
    val timestamp: Long,
)

/** Рівень засвоєння теми за останнім результатом. */
enum class PerformanceLevel(val label: String) {
    LOW("Низький"),
    MEDIUM("Середній"),
    HIGH("Високий"),
}

/**
 * Факти робочої пам'яті про одну тему — результат аналізу збережених спроб.
 * Саме над цими фактами перевіряються умови продукційних правил.
 */
data class TopicFacts(
    val topic: TopicInfo,
    /** Кількість спроб. */
    val attempts: Int,
    /** Результат останньої спроби, %. */
    val lastScore: Int,
    /** Результат передостанньої спроби, % (null, якщо спроба одна). */
    val previousScore: Int?,
    /** Середній результат усіх спроб, %. */
    val averageScore: Int,
    /** Найкращий результат, %. */
    val bestScore: Int,
    /** Кількість низьких результатів поспіль, рахуючи від останньої спроби. */
    val lowStreak: Int,
    /** Рівень засвоєння за останнім результатом. */
    val level: PerformanceLevel,
    /** Час останньої спроби. */
    val lastAttemptAt: Long,
) {
    /** Зміна результату порівняно з попередньою спробою, п. п. */
    val delta: Int? get() = previousScore?.let { lastScore - it }
}

/**
 * Параметри бази знань. Винесені окремо, щоб пороги можна було змінювати
 * без переписування правил.
 */
data class RuleConfig(
    /** Нижче цього порогу результат вважається низьким. */
    val lowThreshold: Int = 60,
    /** Вище цього порогу результат вважається високим. */
    val highThreshold: Int = 80,
    /** Скільки низьких результатів поспіль означає «повернутися до основ». */
    val lowStreakLimit: Int = 3,
    /** Наскільки має змінитися результат, щоб вважатися помітною динамікою, п. п. */
    val trendDelta: Int = 20,
) {
    fun levelOf(score: Int): PerformanceLevel = when {
        score < lowThreshold -> PerformanceLevel.LOW
        score <= highThreshold -> PerformanceLevel.MEDIUM
        else -> PerformanceLevel.HIGH
    }
}
