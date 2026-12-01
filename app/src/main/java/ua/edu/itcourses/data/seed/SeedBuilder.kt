package ua.edu.itcourses.data.seed

import ua.edu.itcourses.data.db.CourseEntity
import ua.edu.itcourses.data.db.QuestionEntity
import ua.edu.itcourses.data.db.TopicEntity

/**
 * Невеликий DSL для зручного опису навчального контенту.
 * Ідентифікатор теми = id курсу * 100 + порядковий номер теми.
 */
class SeedBuilder {
    val courses = mutableListOf<CourseEntity>()
    val topics = mutableListOf<TopicEntity>()
    val questions = mutableListOf<QuestionEntity>()

    fun course(
        id: Long,
        title: String,
        description: String,
        badge: String,
        color: Long,
        block: CourseScope.() -> Unit,
    ) {
        courses += CourseEntity(id, title, description, badge, color)
        CourseScope(id).block()
    }

    inner class CourseScope(private val courseId: Long) {
        private var order = 0

        fun topic(
            title: String,
            material: String,
            basics: String,
            tasks: List<String>,
            block: TopicScope.() -> Unit,
        ) {
            order++
            val topicId = courseId * 100 + order
            topics += TopicEntity(
                id = topicId,
                courseId = courseId,
                orderIndex = order,
                title = title,
                material = material.trimIndent(),
                basics = basics.trimIndent(),
                practiceTasks = tasks.joinToString("\n"),
            )
            TopicScope(topicId).block()
        }
    }

    inner class TopicScope(private val topicId: Long) {
        /** Питання; [correct] — номер правильного варіанта від 1 до 4. */
        fun q(text: String, a: String, b: String, c: String, d: String, correct: Int) {
            require(correct in 1..4) { "correct must be 1..4" }
            questions += QuestionEntity(
                topicId = topicId,
                text = text,
                option1 = a,
                option2 = b,
                option3 = c,
                option4 = d,
                correctIndex = correct - 1,
            )
        }
    }
}
