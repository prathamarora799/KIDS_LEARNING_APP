package com.pratham.final_prj;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {GameResultEntity.class}, version = 1, exportSchema = false)
public abstract class Resultdb extends RoomDatabase {
    private static final String DB_NAME = "resultdb";
    private static volatile Resultdb instance;

    public abstract GameResultDAO gameResultDao();

    public static Resultdb getInstance(Context ctx) {
        if (instance == null) {
            synchronized (Resultdb.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(ctx.getApplicationContext(), Resultdb.class, DB_NAME)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
