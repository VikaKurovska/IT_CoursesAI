package ua.edu.itcourses.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ua.edu.itcourses.ai.Recommendation
import ua.edu.itcourses.ai.RecommendationType
import ua.edu.itcourses.ui.screens.course.CourseScreen
import ua.edu.itcourses.ui.screens.home.HomeScreen
import ua.edu.itcourses.ui.screens.progress.ProgressScreen
import ua.edu.itcourses.ui.screens.quiz.QuizScreen
import ua.edu.itcourses.ui.screens.recommendations.RecommendationsScreen
import ua.edu.itcourses.ui.screens.topic.TopicFocus
import ua.edu.itcourses.ui.screens.topic.TopicScreen

/** Маршрути навігації. */
object Routes {
    const val HOME = "home"
    const val PROGRESS = "progress"
    const val RECOMMENDATIONS = "recommendations"
    const val COURSE = "course/{courseId}"
    const val TOPIC = "topic/{topicId}?focus={focus}"
    const val QUIZ = "quiz/{topicId}"

    fun course(id: Long) = "course/$id"
    fun topic(id: Long, focus: TopicFocus = TopicFocus.NONE) = "topic/$id?focus=${focus.name}"
    fun quiz(id: Long) = "quiz/$id"
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    TabItem(Routes.HOME, "Курси", Icons.Filled.Home),
    TabItem(Routes.PROGRESS, "Прогрес", Icons.Filled.DateRange),
    TabItem(Routes.RECOMMENDATIONS, "Поради", Icons.Filled.Star),
)

/** Перехід за рекомендацією модуля: кожен тип рекомендації веде у свій розділ. */
fun NavHostController.openRecommendation(rec: Recommendation) {
    when (rec.type) {
        RecommendationType.BACK_TO_BASICS -> navigate(Routes.topic(rec.topicId, TopicFocus.BASICS))
        RecommendationType.PRACTICE -> navigate(Routes.topic(rec.topicId, TopicFocus.PRACTICE))
        RecommendationType.NEXT_TOPIC -> navigate(Routes.topic(rec.targetTopicId ?: rec.topicId))
        RecommendationType.COURSE_COMPLETED -> switchTab(Routes.HOME)
        RecommendationType.REVIEW_MATERIAL,
        RecommendationType.DECLINE,
        RecommendationType.PROGRESS,
        -> navigate(Routes.topic(rec.topicId))
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTopLevel = tabs.any { it.route == route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(titleFor(route)) },
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.switchTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(
                    onCourseClick = { nav.navigate(Routes.course(it)) },
                    onRecommendationAction = nav::openRecommendation,
                    onOpenRecommendations = { nav.switchTab(Routes.RECOMMENDATIONS) },
                )
            }
            composable(Routes.PROGRESS) { ProgressScreen() }
            composable(Routes.RECOMMENDATIONS) {
                RecommendationsScreen(onRecommendationAction = nav::openRecommendation)
            }
            composable(
                Routes.COURSE,
                arguments = listOf(navArgument("courseId") { type = NavType.LongType }),
            ) {
                CourseScreen(
                    onTopicClick = { nav.navigate(Routes.topic(it)) },
                    onRecommendationAction = nav::openRecommendation,
                )
            }
            composable(
                Routes.TOPIC,
                arguments = listOf(
                    navArgument("topicId") { type = NavType.LongType },
                    navArgument("focus") { type = NavType.StringType; defaultValue = TopicFocus.NONE.name },
                ),
            ) {
                TopicScreen(
                    onStartQuiz = { nav.navigate(Routes.quiz(it)) },
                    onRecommendationAction = nav::openRecommendation,
                )
            }
            composable(
                Routes.QUIZ,
                arguments = listOf(navArgument("topicId") { type = NavType.LongType }),
            ) {
                QuizScreen(
                    onRecommendationAction = { rec ->
                        // Закриваємо тест, щоб «Назад» не повертав до вже пройденого тесту
                        nav.popBackStack()
                        nav.openRecommendation(rec)
                    },
                    onBackToTopic = { nav.popBackStack() },
                )
            }
        }
    }
}

private fun titleFor(route: String?): String = when (route) {
    Routes.HOME -> "IT Курси AI"
    Routes.PROGRESS -> "Прогрес"
    Routes.RECOMMENDATIONS -> "Рекомендації"
    Routes.COURSE -> "Курс"
    Routes.TOPIC -> "Навчальний матеріал"
    Routes.QUIZ -> "Тестування"
    else -> ""
}
