package ua.edu.itcourses.ai

/**
 * Машина логічного виведення (прямий ланцюжок міркувань).
 *
 * Цикл роботи для кожної теми:
 *  1. Зіставлення — перевіряються умови всіх правил бази знань на фактах теми;
 *     правила, що підійшли, утворюють конфліктну множину.
 *  2. Розв'язання конфлікту — з основних правил (MAIN) обирається одне
 *     з найвищим пріоритетом; додаткові (SUPPLEMENTARY) спрацьовують усі.
 *  3. Виконання — обрані правила формують рекомендації.
 * Наприкінці всі рекомендації впорядковуються за пріоритетом і часом.
 */
class RecommendationEngine(
    private val rules: List<ProductionRule> = KnowledgeBase.rules,
    private val config: RuleConfig = RuleConfig(),
) {
    private val extractor = FactExtractor(config)

    /** Повний аналіз усіх збережених результатів. */
    fun analyze(topics: List<TopicInfo>, attempts: List<Attempt>): AnalysisReport {
        val facts = extractor.extract(topics, attempts)
        val recommendations = facts
            .flatMap { infer(it) }
            .sortedWith(
                compareByDescending<Recommendation> { it.priority }
                    .thenByDescending { it.createdFrom.lastAttemptAt },
            )
        return AnalysisReport(facts, recommendations, topics.size)
    }

    /** Виведення для однієї теми (використовується і на екрані результату тесту). */
    fun infer(facts: TopicFacts): List<Recommendation> {
        // 1. Зіставлення: формуємо конфліктну множину
        val conflictSet = rules.filter { it.matches(facts, config) }
        if (conflictSet.isEmpty()) return emptyList()
        val conflictIds = conflictSet.map { it.id }

        // 2. Розв'язання конфлікту
        val mainRule = conflictSet
            .filter { it.group == RuleGroup.MAIN }
            .maxByOrNull { it.priority }
        val supplementary = conflictSet.filter { it.group == RuleGroup.SUPPLEMENTARY }

        // 3. Виконання обраних правил
        return (listOfNotNull(mainRule) + supplementary)
            .map { it.conclude(facts, config).copy(conflictSet = conflictIds) }
    }
}
