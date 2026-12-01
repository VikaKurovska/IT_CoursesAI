package ua.edu.itcourses.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ua.edu.itcourses.ItCoursesApp
import ua.edu.itcourses.ui.screens.course.CourseViewModel
import ua.edu.itcourses.ui.screens.home.HomeViewModel
import ua.edu.itcourses.ui.screens.progress.ProgressViewModel
import ua.edu.itcourses.ui.screens.quiz.QuizViewModel
import ua.edu.itcourses.ui.screens.recommendations.RecommendationsViewModel
import ua.edu.itcourses.ui.screens.topic.TopicViewModel

/** Фабрика ViewModel-ів: передає їм репозиторій з AppContainer та аргументи навігації. */
object AppViewModels {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { HomeViewModel(app().container.repository) }
        initializer { ProgressViewModel(app().container.repository) }
        initializer { RecommendationsViewModel(app().container.repository) }
        initializer { CourseViewModel(app().container.repository, createSavedStateHandle()) }
        initializer { TopicViewModel(app().container.repository, createSavedStateHandle()) }
        initializer { QuizViewModel(app().container.repository, createSavedStateHandle()) }
    }

    private fun androidx.lifecycle.viewmodel.CreationExtras.app(): ItCoursesApp =
        this[APPLICATION_KEY] as ItCoursesApp
}
