package ua.edu.itcourses

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ua.edu.itcourses.ai.RecommendationEngine
import ua.edu.itcourses.data.LearningRepository
import ua.edu.itcourses.data.db.AppDatabase

/** Простий контейнер залежностей: створює базу, інтелектуальний модуль і репозиторій. */
class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.create(context)
    val engine: RecommendationEngine = RecommendationEngine()
    val repository: LearningRepository = LearningRepository(database, engine)
}

class ItCoursesApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Під час першого запуску заповнюємо базу курсами, темами та тестами
        appScope.launch { container.repository.ensureSeeded() }
    }
}
