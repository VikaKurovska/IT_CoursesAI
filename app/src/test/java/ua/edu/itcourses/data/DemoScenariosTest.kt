package ua.edu.itcourses.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.edu.itcourses.ai.Attempt
import ua.edu.itcourses.ai.RecommendationEngine
import ua.edu.itcourses.ai.TopicInfo
import ua.edu.itcourses.data.seed.SeedData

/** Прогін демонстраційних сценаріїв через інтелектуальний модуль на реальному навчальному контенті. */
class DemoScenariosTest {

    private val engine = RecommendationEngine()

    private val topicInfos: List<TopicInfo> by lazy {
        val content = SeedData.content
        val courses = content.courses.associateBy { it.id }
        content.topics.groupBy { it.courseId }.flatMap { (courseId, topics) ->
            val sorted = topics.sortedBy { it.orderIndex }
            sorted.mapIndexed { i, t ->
                TopicInfo(t.id, courseId, courses.getValue(courseId).title, t.title, t.orderIndex, sorted.getOrNull(i + 1)?.id, sorted.getOrNull(i + 1)?.title)
            }
        }
    }

    private fun analyze(scenario: DemoScenario) =
        engine.analyze(topicInfos, DemoData.resultsFor(scenario, now = 1_000_000_000L).map { Attempt(it.topicId, it.scorePercent, it.timestamp) })

    @Test
    fun `seed content is complete`() {
        val content = SeedData.content
        assertEquals(6, content.courses.size)
        assertEquals(18, content.topics.size)
        assertEquals(90, content.questions.size)
        content.topics.forEach { topic -> assertEquals(5, content.questions.count { it.topicId == topic.id }) }
    }

    @Test
    fun `all rules scenario fires every rule of the knowledge base`() {
        val fired = analyze(DemoScenario.ALL_RULES).recommendations.map { it.ruleId }.toSet()
        assertEquals(setOf("R1", "R2", "R3", "R4", "R5", "R6", "R7"), fired)
    }

    @Test
    fun `print scenario report`() {
        DemoScenario.entries.forEach { scenario ->
            val report = analyze(scenario)
            println("SCENARIO|${scenario.title}|${report.testedTopics}|${report.averageScore}|${report.masteredTopics}|${report.weakTopics}")
            report.recommendations.forEach { r ->
                val f = r.createdFrom
                val history = DemoData.resultsFor(scenario).filter { it.topicId == r.topicId }.joinToString(" → ") { "${it.scorePercent}" }
                println("REC|${scenario.title}|${f.topic.courseTitle}: ${f.topic.title}|$history|${r.conflictSet.joinToString(", ")}|${r.ruleId}|${r.type.label}|${r.priority}")
            }
            assertTrue(report.recommendations.isNotEmpty())
        }
    }
}
