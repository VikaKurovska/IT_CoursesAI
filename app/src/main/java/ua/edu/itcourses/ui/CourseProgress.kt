package ua.edu.itcourses.ui

import ua.edu.itcourses.ai.AnalysisReport
import ua.edu.itcourses.ai.PerformanceLevel
import ua.edu.itcourses.data.db.CourseEntity
import ua.edu.itcourses.data.db.TopicEntity

/** Зведений прогрес по курсу для карток на екранах. */
data class CourseProgress(
    val course: CourseEntity,
    val totalTopics: Int,
    val testedTopics: Int,
    val masteredTopics: Int,
    val averageScore: Int?,
) {
    val fraction: Float get() = if (totalTopics == 0) 0f else masteredTopics.toFloat() / totalTopics
}

fun buildCourseProgress(
    courses: List<CourseEntity>,
    topics: List<TopicEntity>,
    report: AnalysisReport,
): List<CourseProgress> {
    val topicsByCourse = topics.groupBy { it.courseId }
    val factsByCourse = report.facts.groupBy { it.topic.courseId }
    return courses.map { course ->
        val facts = factsByCourse[course.id].orEmpty()
        CourseProgress(
            course = course,
            totalTopics = topicsByCourse[course.id]?.size ?: 0,
            testedTopics = facts.size,
            masteredTopics = facts.count { it.level == PerformanceLevel.HIGH },
            averageScore = facts.takeIf { it.isNotEmpty() }?.map { it.lastScore }?.average()?.toInt(),
        )
    }
}
