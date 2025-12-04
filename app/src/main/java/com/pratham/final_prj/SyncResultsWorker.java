package com.pratham.final_prj;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;


public class SyncResultsWorker extends Worker {
    private static final String TAG = "SyncResultsWorker";

    public SyncResultsWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        QuizDao dao = db.quizDao();

        List<LocalResult> pending = dao.getPendingResults();
        if (pending == null || pending.isEmpty()) {
            Log.d(TAG, "No pending results to sync");
            return Result.success();
        }

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();

        for (LocalResult r : pending) {
            Map<String, Object> m = new HashMap<>();
            m.put("uid", r.uid);
            m.put("childId", r.childId);
            m.put("quizId", r.quizId);
            m.put("score", r.score);
            m.put("total", r.total);
            m.put("timestamp", r.timestamp);

            try {
                // block until Firestore operation completes
                DocumentReference addedRef = Tasks.await(firestore.collection("results").add(m));
                if (addedRef == null) {
                    Log.e(TAG, "Upload returned null DocumentReference for local id: " + r.id);
                    return Result.retry();
                } else {
                    // mark local row as synced
                    dao.markResultSynced(r.id);
                }
            } catch (InterruptedException ie) {
                // restore interrupted state and ask workmanager to retry later
                Thread.currentThread().interrupt();
                Log.e(TAG, "Upload interrupted", ie);
                return Result.retry();
            } catch (ExecutionException ee) {
                Log.e(TAG, "Upload failed", ee);
                // network / server error -> retry later
                return Result.retry();
            } catch (Exception ex) {
                Log.e(TAG, "Unexpected error while uploading result id=" + r.id, ex);
                return Result.retry();
            }
        }

        Log.d(TAG, "All pending results synced");
        return Result.success();
    }
}
