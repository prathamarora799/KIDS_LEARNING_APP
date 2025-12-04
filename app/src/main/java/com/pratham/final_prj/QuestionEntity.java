package com.pratham.final_prj;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "questions")
public class QuestionEntity {
    @PrimaryKey @NonNull
    public String questionId;
    public String quizId;
    public String text;
    public String optionsJson; // JSON string
    public int correctIndex;
}
