package ua.edu.itcourses.ai

/** Тип рекомендації — висновок продукційного правила. */
enum class RecommendationType(val label: String) {
    BACK_TO_BASICS("Повернутися до основ"),
    REVIEW_MATERIAL("Повторити матеріал"),
    PRACTICE("Практичні завдання"),
    NEXT_TOPIC("Перейти до наступної теми"),
    COURSE_COMPLETED("Курс завершено"),
    PROGRESS("Позитивна динаміка"),
    DECLINE("Зниження результату"),
}

/** Рекомендація, сформована машиною виведення. */
data class Recommendation(
    val type: RecommendationType,
    val topicId: Long,
    val courseId: Long,
    val title: String,
    val message: String,
    /** Тема, яку варто відкрити (може бути наступною темою курсу). */
    val targetTopicId: Long?,
    /** Правило, що спрацювало. */
    val ruleId: String,
    /** Пояснення: чому система дійшла такого висновку. */
    val explanation: String,
    /** Пріоритет (важливість) рекомендації. */
    val priority: Int,
    /** Конфліктна множина — усі правила, умови яких виконалися для цієї теми. */
    val conflictSet: List<String>,
    val createdFrom: TopicFacts,
)

/** Підсумок аналізу всіх результатів користувача. */
data class AnalysisReport(
    val facts: List<TopicFacts>,
    val recommendations: List<Recommendation>,
    val totalTopics: Int,
) {
    val testedTopics: Int get() = facts.size
    val masteredTopics: Int get() = facts.count { it.level == PerformanceLevel.HIGH }
    val weakTopics: Int get() = facts.count { it.level == PerformanceLevel.LOW }
    val averageScore: Int get() = if (facts.isEmpty()) 0 else facts.map { it.lastScore }.average().toInt()

    /** Найважливіша рекомендація — показується на головному екрані. */
    val main: Recommendation? get() = recommendations.firstOrNull()

    fun forTopic(topicId: Long): List<Recommendation> = recommendations.filter { it.topicId == topicId }
    fun factsFor(topicId: Long): TopicFacts? = facts.firstOrNull { it.topic.topicId == topicId }

    companion object {
        val EMPTY = AnalysisReport(emptyList(), emptyList(), 0)
    }
}
