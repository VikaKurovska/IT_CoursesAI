package ua.edu.itcourses.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.edu.itcourses.ai.AnalysisReport
import ua.edu.itcourses.ai.Attempt
import ua.edu.itcourses.ai.RecommendationEngine
import ua.edu.itcourses.ai.TopicInfo
import ua.edu.itcourses.data.db.AppDatabase
import ua.edu.itcourses.data.db.CourseEntity
import ua.edu.itcourses.data.db.QuestionEntity
import ua.edu.itcourses.data.db.TestResultEntity
import ua.edu.itcourses.data.db.TopicEntity
import ua.edu.itcourses.data.seed.SeedData

/**
 * Репозиторій — єдина точка доступу до даних для екранів.
 * Також з'єднує базу даних з інтелектуальним модулем.
 */
class LearningRepository(
    private val db: AppDatabase,
    private val engine: RecommendationEngine,
) {
    private val courseDao = db.courseDao()
    private val topicDao = db.topicDao()
    private val questionDao = db.questionDao()
    private val resultDao = db.testResultDao()

    @Volatile
    private var topicInfoCache: List<TopicInfo>? = null

    /** Заповнює базу початковими курсами під час першого запуску. */
    suspend fun ensureSeeded() {
        if (courseDao.count() > 0) return
        val content = SeedData.content
        courseDao.insertAll(content.courses)
        topicDao.insertAll(content.topics)
        questionDao.insertAll(content.questions)
    }

    fun observeCourses(): Flow<List<CourseEntity>> = courseDao.observeAll()
    fun observeResults(): Flow<List<TestResultEntity>> = resultDao.observeAll()

    suspend fun getCourse(id: Long): CourseEntity? = courseDao.getById(id)
    suspend fun getTopics(courseId: Long): List<TopicEntity> = topicDao.getByCourse(courseId)
    suspend fun getAllTopics(): List<TopicEntity> = topicDao.getAll()
    suspend fun getTopic(id: Long): TopicEntity? = topicDao.getById(id)
    suspend fun getQuestions(topicId: Long): List<QuestionEntity> = questionDao.getByTopic(topicId)

    /** Зберігає результат тесту та повертає збережений запис. */
    suspend fun saveResult(topicId: Long, correct: Int, total: Int): TestResultEntity {
        val result = TestResultEntity(
            topicId = topicId,
            correctAnswers = correct,
            totalQuestions = total,
            scorePercent = if (total == 0) 0 else correct * 100 / total,
            timestamp = System.currentTimeMillis(),
        )
        return result.copy(id = resultDao.insert(result))
    }

    suspend fun insertResults(results: List<TestResultEntity>) = resultDao.insertAll(results)
    suspend fun clearResults() = resultDao.deleteAll()

    /** Перелік тем у форматі, зрозумілому інтелектуальному модулю. */
    suspend fun topicInfos(): List<TopicInfo> {
        topicInfoCache?.let { return it }
        val courses = courseDao.getAll().associateBy { it.id }
        val infos = topicDao.getAll()
            .groupBy { it.courseId }
            .flatMap { (courseId, topics) ->
                val sorted = topics.sortedBy { it.orderIndex }
                sorted.mapIndexed { index, topic ->
                    val next = sorted.getOrNull(index + 1)
                    TopicInfo(
                        topicId = topic.id,
                        courseId = courseId,
                        courseTitle = courses[courseId]?.title.orEmpty(),
                        title = topic.title,
                        orderIndex = topic.orderIndex,
                        nextTopicId = next?.id,
                        nextTopicTitle = next?.title,
                    )
                }
            }
        // Кешуємо лише заповнений список (на першому запуску база може ще заповнюватися)
        if (infos.isNotEmpty()) topicInfoCache = infos
        return infos
    }

    /**
     * Потік аналітичних звітів: щойно в базі з'являється новий результат,
     * інтелектуальний модуль повторно аналізує всі дані.
     */
    fun observeAnalysis(): Flow<AnalysisReport> = resultDao.observeAll().map { results ->
        engine.analyze(topicInfos(), results.map { it.toAttempt() })
    }

    /** Аналіз однієї теми одразу після проходження тесту. */
    suspend fun analyzeTopic(topicId: Long): AnalysisReport {
        val attempts = resultDao.getAll().filter { it.topicId == topicId }.map { it.toAttempt() }
        val topics = topicInfos().filter { it.topicId == topicId }
        return engine.analyze(topics, attempts)
    }

    private fun TestResultEntity.toAttempt() = Attempt(topicId, scorePercent, timestamp)
}
