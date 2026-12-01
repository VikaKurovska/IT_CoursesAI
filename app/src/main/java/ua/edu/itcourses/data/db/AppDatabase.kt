package ua.edu.itcourses.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальна база даних застосунку (Room / SQLite). */
@Database(
    entities = [
        CourseEntity::class,
        TopicEntity::class,
        QuestionEntity::class,
        TestResultEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao
    abstract fun topicDao(): TopicDao
    abstract fun questionDao(): QuestionDao
    abstract fun testResultDao(): TestResultDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "it_courses.db").build()
    }
}
