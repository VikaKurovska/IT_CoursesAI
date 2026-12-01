package ua.edu.itcourses.ai

/**
 * Перший етап роботи модуля: перетворює «сирі» результати тестів
 * на факти робочої пам'яті для кожної теми.
 */
class FactExtractor(private val config: RuleConfig = RuleConfig()) {

    fun extract(topics: List<TopicInfo>, attempts: List<Attempt>): List<TopicFacts> {
        val byTopic = attempts.groupBy { it.topicId }
        return topics.mapNotNull { topic ->
            val history = byTopic[topic.topicId]
                ?.sortedBy { it.timestamp }
                ?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            factsFor(topic, history)
        }
    }

    fun factsFor(topic: TopicInfo, history: List<Attempt>): TopicFacts {
        val scores = history.map { it.scorePercent }
        val last = scores.last()
        return TopicFacts(
            topic = topic,
            attempts = scores.size,
            lastScore = last,
            previousScore = scores.getOrNull(scores.size - 2),
            averageScore = scores.average().toInt(),
            bestScore = scores.max(),
            lowStreak = scores.asReversed().takeWhile { it < config.lowThreshold }.size,
            level = config.levelOf(last),
            lastAttemptAt = history.last().timestamp,
        )
    }
}
