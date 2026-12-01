package ua.edu.itcourses.ai

/**
 * Група правила.
 * MAIN — основні правила: для однієї теми спрацьовує лише одне з них (найвищий пріоритет).
 * SUPPLEMENTARY — додаткові правила-спостереження: спрацьовують усі, чиї умови виконані.
 */
enum class RuleGroup { MAIN, SUPPLEMENTARY }

/**
 * Продукційне правило виду «ЯКЩО <умова> ТО <дія>».
 * [condition] та [action] — текстовий опис для екрана «База знань».
 */
abstract class ProductionRule(
    val id: String,
    val name: String,
    val condition: String,
    val action: String,
    val priority: Int,
    val group: RuleGroup,
) {
    /** Перевірка умови (лівої частини правила) на фактах робочої пам'яті. */
    abstract fun matches(f: TopicFacts, c: RuleConfig): Boolean

    /** Виконання дії (правої частини правила) — формування рекомендації. */
    abstract fun conclude(f: TopicFacts, c: RuleConfig): Recommendation

    protected fun recommendation(
        f: TopicFacts,
        type: RecommendationType,
        message: String,
        explanation: String,
        target: Long? = f.topic.topicId,
    ) = Recommendation(
        type = type,
        topicId = f.topic.topicId,
        courseId = f.topic.courseId,
        title = "${f.topic.courseTitle}: ${f.topic.title}",
        message = message,
        targetTopicId = target,
        ruleId = id,
        explanation = explanation,
        priority = priority,
        conflictSet = emptyList(),
        createdFrom = f,
    )
}

/** R1. Серія низьких результатів — повернутися до основ теми. */
object LowStreakRule : ProductionRule(
    id = "R1",
    name = "Серія низьких результатів",
    condition = "кількість результатів < 60% поспіль ≥ 3",
    action = "рекомендувати повернутися до основ теми",
    priority = 100,
    group = RuleGroup.MAIN,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) = f.lowStreak >= c.lowStreakLimit

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.BACK_TO_BASICS,
        message = "Невдалих спроб поспіль: ${f.lowStreak}. Повторення того самого матеріалу не допомагає — " +
            "поверніться до основних понять теми, розберіть їх по одному і лише потім проходьте тест знову.",
        explanation = "Останні ${f.lowStreak} результати нижчі за ${c.lowThreshold}% " +
            "(поріг серії — ${c.lowStreakLimit}).",
    )
}

/** R2. Низький результат — повторити матеріал. */
object LowScoreRule : ProductionRule(
    id = "R2",
    name = "Низький результат",
    condition = "результат < 60%",
    action = "рекомендувати повторити навчальний матеріал",
    priority = 80,
    group = RuleGroup.MAIN,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) = f.lastScore < c.lowThreshold

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.REVIEW_MATERIAL,
        message = "Результат ${f.lastScore}% показує прогалини в знаннях. Уважно перечитайте навчальний " +
            "матеріал теми та пройдіть тест повторно.",
        explanation = "Останній результат ${f.lastScore}% < ${c.lowThreshold}%.",
    )
}

/** R3. Середній результат — виконати практичні завдання. */
object MediumScoreRule : ProductionRule(
    id = "R3",
    name = "Середній результат",
    condition = "60% ≤ результат ≤ 80%",
    action = "рекомендувати додаткові практичні завдання",
    priority = 60,
    group = RuleGroup.MAIN,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) =
        f.lastScore >= c.lowThreshold && f.lastScore <= c.highThreshold

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.PRACTICE,
        message = "Базові знання є (${f.lastScore}%), але їх варто закріпити. Виконайте практичні " +
            "завдання до теми, після чого пройдіть тест ще раз.",
        explanation = "Результат ${f.lastScore}% у межах [${c.lowThreshold}%; ${c.highThreshold}%].",
    )
}

/** R4. Курс завершено — остання тема курсу засвоєна. */
object CourseCompletedRule : ProductionRule(
    id = "R4",
    name = "Завершення курсу",
    condition = "результат > 80% І тема остання в курсі",
    action = "повідомити про завершення курсу та запропонувати інший курс",
    priority = 50,
    group = RuleGroup.MAIN,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) =
        f.lastScore > c.highThreshold && f.topic.isLastInCourse

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.COURSE_COMPLETED,
        message = "Чудово! Остання тема курсу «${f.topic.courseTitle}» засвоєна на ${f.lastScore}%. " +
            "Оберіть новий курс у каталозі.",
        explanation = "Результат ${f.lastScore}% > ${c.highThreshold}% і тема «${f.topic.title}» остання в курсі.",
        target = null,
    )
}

/** R5. Високий результат — перейти до наступної теми. */
object HighScoreRule : ProductionRule(
    id = "R5",
    name = "Високий результат",
    condition = "результат > 80% І існує наступна тема",
    action = "рекомендувати перехід до наступної теми",
    priority = 40,
    group = RuleGroup.MAIN,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) =
        f.lastScore > c.highThreshold && !f.topic.isLastInCourse

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.NEXT_TOPIC,
        message = "Тему засвоєно на ${f.lastScore}%. Переходьте до наступної теми: «${f.topic.nextTopicTitle}».",
        explanation = "Результат ${f.lastScore}% > ${c.highThreshold}%.",
        target = f.topic.nextTopicId,
    )
}

/** R6. Помітне зростання результату. */
object ProgressRule : ProductionRule(
    id = "R6",
    name = "Позитивна динаміка",
    condition = "результат зріс порівняно з попередньою спробою на ≥ 20 п. п. І результат ≥ 60%",
    action = "відзначити прогрес користувача",
    priority = 20,
    group = RuleGroup.SUPPLEMENTARY,
) {
    // Зростання відзначаємо лише тоді, коли досягнуто хоча б середнього рівня,
    // інакше «похвала» суперечила б рекомендаціям R1/R2
    override fun matches(f: TopicFacts, c: RuleConfig) =
        (f.delta ?: 0) >= c.trendDelta && f.lastScore >= c.lowThreshold

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.PROGRESS,
        message = "Результат покращився з ${f.previousScore}% до ${f.lastScore}%. Обраний підхід до навчання працює!",
        explanation = "Зміна результату: +${f.delta} п. п. (поріг ${c.trendDelta}).",
    )
}

/** R7. Помітне зниження результату. */
object DeclineRule : ProductionRule(
    id = "R7",
    name = "Зниження результату",
    condition = "результат знизився порівняно з попередньою спробою на ≥ 20 п. п.",
    action = "попередити про можливе забування матеріалу",
    priority = 30,
    group = RuleGroup.SUPPLEMENTARY,
) {
    override fun matches(f: TopicFacts, c: RuleConfig) = (f.delta ?: 0) <= -c.trendDelta

    override fun conclude(f: TopicFacts, c: RuleConfig) = recommendation(
        f = f,
        type = RecommendationType.DECLINE,
        message = "Результат знизився з ${f.previousScore}% до ${f.lastScore}%. Можливо, матеріал почав " +
            "забуватися — варто його освіжити.",
        explanation = "Зміна результату: ${f.delta} п. п. (поріг −${c.trendDelta}).",
    )
}

/** База знань — повний набір правил. */
object KnowledgeBase {
    val rules: List<ProductionRule> = listOf(
        LowStreakRule,
        LowScoreRule,
        MediumScoreRule,
        CourseCompletedRule,
        HighScoreRule,
        ProgressRule,
        DeclineRule,
    )
}
