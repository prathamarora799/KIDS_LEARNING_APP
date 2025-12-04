package com.pratham.final_prj;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "quizzes")
public class QuizEntity {
    @PrimaryKey @NonNull
    public String quizId;
    public String title;
    public String description;
    public String status;
    public long fetchedAt;
}
