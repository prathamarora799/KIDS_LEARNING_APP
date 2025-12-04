package com.pratham.final_prj;

import androidx.room.*;
import java.util.List;

@Dao
public interface QuizDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertQuiz(QuizEntity q);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertQuestions(List<QuestionEntity> q);

    @Query("SELECT * FROM quizzes WHERE quizId = :id")
    QuizEntity getQuiz(String id);

    @Query("SELECT * FROM questions WHERE quizId = :quizId")
    List<QuestionEntity> getQuestionsForQuiz(String quizId);

    @Insert
    long insertResult(LocalResult r);

    @Query("SELECT * FROM results WHERE synced = 0")
    List<LocalResult> getPendingResults();

    @Query("UPDATE results SET synced = 1 WHERE id = :id")
    void markResultSynced(long id);
}
