package ua.edu.itcourses.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY id")
    fun observeAll(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY id")
    suspend fun getAll(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun getById(id: Long): CourseEntity?

    @Query("SELECT COUNT(*) FROM courses")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(courses: List<CourseEntity>)
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY courseId, orderIndex")
    suspend fun getAll(): List<TopicEntity>

    @Query("SELECT * FROM topics WHERE courseId = :courseId ORDER BY orderIndex")
    suspend fun getByCourse(courseId: Long): List<TopicEntity>

    @Query("SELECT * FROM topics WHERE id = :id")
    suspend fun getById(id: Long): TopicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(topics: List<TopicEntity>)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE topicId = :topicId ORDER BY id")
    suspend fun getByTopic(topicId: Long): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)
}

@Dao
interface TestResultDao {
    /** Усі результати у хронологічному порядку; Flow оновлюється після кожного нового тесту. */
    @Query("SELECT * FROM test_results ORDER BY timestamp, id")
    fun observeAll(): Flow<List<TestResultEntity>>

    @Query("SELECT * FROM test_results ORDER BY timestamp, id")
    suspend fun getAll(): List<TestResultEntity>

    @Insert
    suspend fun insert(result: TestResultEntity): Long

    @Insert
    suspend fun insertAll(results: List<TestResultEntity>)

    @Query("DELETE FROM test_results")
    suspend fun deleteAll()
}
