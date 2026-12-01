package ua.edu.itcourses.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Курс (Kotlin, Python, Java ...). */
@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val description: String,
    /** Короткий текст для значка курсу, наприклад "Kt" або "Py". */
    val badge: String,
    /** Колір курсу у форматі 0xAARRGGBB. */
    val color: Long,
)

/** Навчальна тема курсу з матеріалом, основами та практичними завданнями. */
@Entity(
    tableName = "topics",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("courseId")],
)
data class TopicEntity(
    @PrimaryKey val id: Long,
    val courseId: Long,
    /** Порядковий номер теми в курсі (1, 2, 3 ...). */
    val orderIndex: Int,
    val title: String,
    /** Основний навчальний матеріал. */
    val material: String,
    /** Основи теми — короткий конспект ключових понять. */
    val basics: String,
    /** Практичні завдання, розділені символом нового рядка. */
    val practiceTasks: String,
)

/** Питання тесту з чотирма варіантами відповіді. */
@Entity(
    tableName = "questions",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("topicId")],
)
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val text: String,
    val option1: String,
    val option2: String,
    val option3: String,
    val option4: String,
    /** Індекс правильної відповіді: 0..3. */
    val correctIndex: Int,
) {
    val options: List<String> get() = listOf(option1, option2, option3, option4)
}

/** Результат проходження тесту з теми. */
@Entity(
    tableName = "test_results",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("topicId")],
)
data class TestResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicId: Long,
    val correctAnswers: Int,
    val totalQuestions: Int,
    /** Результат у відсотках 0..100. */
    val scorePercent: Int,
    /** Час проходження (мілісекунди з 1970 р.). */
    val timestamp: Long,
)
