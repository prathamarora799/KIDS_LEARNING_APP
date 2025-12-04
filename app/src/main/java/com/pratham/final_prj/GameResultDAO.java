package com.pratham.final_prj;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface GameResultDAO {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(GameResultEntity e);

    @Query("SELECT * FROM game_results WHERE synced = 0")
    List<GameResultEntity> getPending();

    @Query("UPDATE game_results SET synced = 1 WHERE local_id = :localId")
    void markSynced(String localId);

    @Query("SELECT * FROM game_results WHERE uid = :uid AND childId = :childId ORDER BY timestamp DESC")
    List<GameResultEntity> getAllForUserChild(String uid, String childId);

    @Query("SELECT COUNT(*) FROM game_results WHERE synced = 0")
    int countPending();
}
