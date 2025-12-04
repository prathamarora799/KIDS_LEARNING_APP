package com.pratham.final_prj;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "game_results")
public class GameResultEntity {
    @PrimaryKey(autoGenerate = true)
    public long id; // local DB primary key

    @ColumnInfo(name = "local_id")
    public String localId; // stable UUID used as Firestore doc id

    public String uid;
    public String childId;
    public String gameName;
    public int score;
    public int totalQuestions;
    public int correct;
    public int incorrect;
    public String message;

    // epoch millis
    public long timestamp;

    // false = pending upload; true = uploaded/synced
    public boolean synced;
}
