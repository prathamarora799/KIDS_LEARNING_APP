package com.pratham.final_prj;

import android.content.Context;
import android.util.Log;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.*;
import java.util.concurrent.*;

public class ResultRepo {
    private static final String TAG = "ResultRepo";
    private final Resultdb db;
    private final GameResultDAO dao;
    private final FirebaseFirestore firestore;
    private final ExecutorService exec;
    private volatile boolean syncing = false;

    public ResultRepo(Context ctx) {
        this.db = Resultdb.getInstance(ctx);
        this.dao = db.gameResultDao();
        this.firestore = FirebaseFirestore.getInstance();
        this.exec = Executors.newSingleThreadExecutor();
    }

    // Insert local result (returns localId)
    public String saveLocal(final GameResultEntity e) {
        if (e.localId == null || e.localId.isEmpty()) {
            e.localId = UUID.randomUUID().toString();
        }
        e.timestamp = e.timestamp == 0 ? System.currentTimeMillis() : e.timestamp;
        e.synced = false;
        final String localId = e.localId;

        // run DB write synchronously on repo thread and return localId
        Future<Long> f = exec.submit(() -> dao.insert(e));
        try {
            f.get(); // wait for insert
        } catch (Exception ex) {
            Log.w(TAG, "saveLocal insert failed", ex);
        }
        return localId;
    }

    // Sync pending results to Firestore (idempotent: uses localId as doc id)
    public void syncPending() {
        if (syncing) {
            Log.d(TAG, "syncPending: already running");
            return;
        }
        syncing = true;
        exec.execute(() -> {
            try {
                List<GameResultEntity> pending = dao.getPending();
                Log.d(TAG, "syncPending: found " + (pending == null ? 0 : pending.size()) + " pending results");
                if (pending == null || pending.isEmpty()) return;

                for (GameResultEntity e : pending) {
                    try {
                        if (e.localId == null || e.localId.isEmpty()) {
                            e.localId = UUID.randomUUID().toString();
                        }
                        String uid = e.uid;
                        if (uid == null) {
                            Log.w(TAG, "syncPending: skipping entry with null uid localId=" + e.localId);
                            continue;
                        }
                        CollectionReference cr = firestore.collection("users").document(uid)
                                .collection("children").document(e.childId == null ? "child1" : e.childId)
                                .collection("results");

                        Map<String, Object> map = new HashMap<>();
                        map.put("localId", e.localId);
                        map.put("gameName", e.gameName);
                        map.put("score", e.score);
                        map.put("totalQuestions", e.totalQuestions);
                        map.put("correct", e.correct);
                        map.put("incorrect", e.incorrect);
                        map.put("message", e.message);
                        map.put("timestamp", com.google.firebase.firestore.FieldValue.serverTimestamp());

                        // Use localId as document id (idempotent)
                        cr.document(e.localId).set(map)
                                .addOnSuccessListener(a -> {
                                    // mark local row as synced
                                    exec.execute(() -> {
                                        try {
                                            dao.markSynced(e.localId);
                                            Log.d(TAG, "syncPending: marked synced localId=" + e.localId);
                                        } catch (Exception ex) {
                                            Log.w(TAG, "markSynced failed for " + e.localId, ex);
                                        }
                                    });
                                })
                                .addOnFailureListener(err -> {
                                    Log.w(TAG, "Failed to sync localId=" + e.localId, err);
                                });

                        // Small pause to avoid bursting
                        try { Thread.sleep(80); } catch (InterruptedException ignored) {}
                    } catch (Exception ex) {
                        Log.w(TAG, "Error syncing one item", ex);
                    }
                }
            } catch (Exception ex) {
                Log.w(TAG, "syncPending failed", ex);
            } finally {
                syncing = false;
            }
        });
    }

    // Helper: get local results synchronously (runs on repo thread)
    public List<GameResultEntity> getLocalResults(String uid, String childId) {
        Future<List<GameResultEntity>> f = exec.submit(() -> dao.getAllForUserChild(uid, childId));
        try {
            return f.get();
        } catch (Exception e) {
            Log.w(TAG, "getLocalResults failed", e);
            return new ArrayList<>();
        }
    }

    public int countPending() {
        Future<Integer> f = exec.submit(() -> dao.countPending());
        try { return f.get(); } catch (Exception e) { return 0; }
    }
}
