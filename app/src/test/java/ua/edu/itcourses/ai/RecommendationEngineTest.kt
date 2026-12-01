package ua.edu.itcourses.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private val engine = RecommendationEngine()

    private val topic1 = TopicInfo(101, 1, "Kotlin", "Змінні", 1, nextTopicId = 102, nextTopicTitle = "Функції")
    private val topic3 = TopicInfo(103, 1, "Kotlin", "Класи", 3, nextTopicId = null, nextTopicTitle = null)

    private fun run(topic: TopicInfo, vararg scores: Int): List<Recommendation> {
        val attempts = scores.mapIndexed { i, s -> Attempt(topic.topicId, s, timestamp = i.toLong()) }
        return engine.analyze(listOf(topic), attempts).recommendations
    }

    private fun mainType(topic: TopicInfo, vararg scores: Int) = run(topic, *scores).first().type

    @Test
    fun `score below 60 recommends reviewing material`() {
        assertEquals(RecommendationType.REVIEW_MATERIAL, mainType(topic1, 40))
        assertEquals(RecommendationType.REVIEW_MATERIAL, mainType(topic1, 59))
    }

    @Test
    fun `score between 60 and 80 recommends practice`() {
        assertEquals(RecommendationType.PRACTICE, mainType(topic1, 60))
        assertEquals(RecommendationType.PRACTICE, mainType(topic1, 70))
        assertEquals(RecommendationType.PRACTICE, mainType(topic1, 80))
    }

    @Test
    fun `score above 80 recommends next topic`() {
        val rec = run(topic1, 100).first()
        assertEquals(RecommendationType.NEXT_TOPIC, rec.type)
        assertEquals(102L, rec.targetTopicId)
    }

    @Test
    fun `high score on last topic completes the course`() {
        val rec = run(topic3, 100).first()
        assertEquals(RecommendationType.COURSE_COMPLETED, rec.type)
        assertNull(rec.targetTopicId)
    }

    @Test
    fun `three low results in a row recommend going back to basics`() {
        val recs = run(topic1, 40, 20, 40)
        assertEquals(RecommendationType.BACK_TO_BASICS, recs.first().type)
        // R2 теж підходить, але програє конфлікт через нижчий пріоритет
        assertTrue(recs.first().conflictSet.containsAll(listOf("R1", "R2")))
        assertTrue(recs.none { it.type == RecommendationType.REVIEW_MATERIAL })
    }

    @Test
    fun `streak is broken by a good result`() {
        assertEquals(RecommendationType.REVIEW_MATERIAL, mainType(topic1, 20, 20, 60, 40))
    }

    @Test
    fun `big improvement adds progress note`() {
        val types = run(topic1, 20, 80).map { it.type }
        assertEquals(listOf(RecommendationType.PRACTICE, RecommendationType.PROGRESS), types)
    }

    @Test
    fun `improvement that is still low is not praised`() {
        val types = run(topic1, 20, 40).map { it.type }
        assertEquals(listOf(RecommendationType.REVIEW_MATERIAL), types)
    }

    @Test
    fun `big decline adds warning`() {
        val types = run(topic1, 100, 40).map { it.type }.toSet()
        assertEquals(setOf(RecommendationType.REVIEW_MATERIAL, RecommendationType.DECLINE), types)
    }

    @Test
    fun `topics without attempts produce no recommendations`() {
        val report = engine.analyze(listOf(topic1, topic3), emptyList())
        assertTrue(report.recommendations.isEmpty())
        assertEquals(0, report.testedTopics)
    }

    @Test
    fun `recommendations are ordered by priority`() {
        val attempts = listOf(
            Attempt(101, 100, 1),
            Attempt(103, 20, 2), Attempt(103, 20, 3), Attempt(103, 20, 4),
        )
        val recs = engine.analyze(listOf(topic1, topic3), attempts).recommendations
        assertEquals(RecommendationType.BACK_TO_BASICS, recs.first().type)
        assertEquals(RecommendationType.NEXT_TOPIC, recs.last().type)
    }

    @Test
    fun `custom thresholds change the decision`() {
        val strict = RecommendationEngine(config = RuleConfig(lowThreshold = 70))
        val attempts = listOf(Attempt(101, 65, 1))
        val rec = strict.analyze(listOf(topic1), attempts).recommendations.first()
        assertEquals(RecommendationType.REVIEW_MATERIAL, rec.type)
    }

    @Test
    fun `fact extractor computes streak, average and best`() {
        val facts = FactExtractor().factsFor(
            topic1,
            listOf(Attempt(101, 80, 1), Attempt(101, 40, 2), Attempt(101, 20, 3)),
        )
        assertEquals(2, facts.lowStreak)
        assertEquals(46, facts.averageScore)
        assertEquals(80, facts.bestScore)
        assertEquals(40, facts.previousScore)
        assertEquals(-20, facts.delta)
        assertEquals(PerformanceLevel.LOW, facts.level)
    }
}
