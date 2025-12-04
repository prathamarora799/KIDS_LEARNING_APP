package com.pratham.final_prj;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "results")
public class LocalResult {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String uid;
    public String childId;
    public String quizId;
    public int score;
    public int total;
    public long timestamp;
    public boolean synced;
}
