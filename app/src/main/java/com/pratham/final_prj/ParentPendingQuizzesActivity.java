package com.pratham.final_prj;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class ParentPendingQuizzesActivity extends AppCompatActivity {

    private static final String TAG = "ParentPendingQuizzes";

    private FirebaseFirestore db;
    private String uid;
    private RecyclerView rvQuizzes;
    private QuizAdapter adapter;
    private final List<QuizModel> quizzes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_parent_pending_quizzes);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        if (uid == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        rvQuizzes = findViewById(R.id.rvQuizzes);
        rvQuizzes.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuizAdapter();
        rvQuizzes.setAdapter(adapter);

        loadQuizzesForThisUser();
    }

    // Load quizzes (pending/published) then client-side sort and filter by user's quizSettings
    private void loadQuizzesForThisUser() {
        quizzes.clear();
        adapter.notifyDataSetChanged();

        db.collection("quizzes")
                .whereIn("status", java.util.Arrays.asList("pending", "published"))
                .get()
                .addOnSuccessListener(qs -> {
                    if (qs == null || qs.isEmpty()) {
                        Toast.makeText(this, "No quizzes created by admin", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    List<DocumentSnapshot> docs = qs.getDocuments();

                    // Sort client-side by createdAt DESC if available
                    Collections.sort(docs, (d1, d2) -> {
                        Object t1 = d1.get("createdAt");
                        Object t2 = d2.get("createdAt");
                        long time1 = (t1 instanceof Timestamp) ? ((Timestamp) t1).toDate().getTime() : 0L;
                        long time2 = (t2 instanceof Timestamp) ? ((Timestamp) t2).toDate().getTime() : 0L;
                        return Long.compare(time2, time1); // descending
                    });

                    // For each quiz doc: check user's quizSettings for enabled==true. If NOT enabled, show as pending.
                    for (DocumentSnapshot doc : docs) {
                        loadQuizIfNotAlreadyApproved(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load quizzes", e);
                    Toast.makeText(this, "Failed to load quizzes: " + (e.getMessage() != null ? e.getMessage() : "unknown"), Toast.LENGTH_LONG).show();
                });
    }

    // For each quiz doc, check users/{uid}/quizSettings/{quizId}
    private void loadQuizIfNotAlreadyApproved(DocumentSnapshot quizDoc) {
        final String quizId = quizDoc.getId();
        db.collection("users").document(uid)
                .collection("quizSettings").document(quizId)
                .get()
                .addOnSuccessListener(settingDoc -> {
                    boolean enabled = settingDoc.exists()
                            && settingDoc.contains("enabled")
                            && Boolean.TRUE.equals(settingDoc.getBoolean("enabled"));

                    if (!enabled) {
                        QuizModel q = new QuizModel();
                        q.id = quizId;
                        q.title = quizDoc.getString("title");
                        q.description = quizDoc.getString("description");
                        q.status = quizDoc.getString("status");
                        quizzes.add(q);
                        adapter.notifyDataSetChanged();
                    }
                })
                .addOnFailureListener(e -> {
                    // on failure show as pending (defensive)
                    QuizModel q = new QuizModel();
                    q.id = quizId;
                    q.title = quizDoc.getString("title");
                    q.description = quizDoc.getString("description");
                    q.status = quizDoc.getString("status");
                    quizzes.add(q);
                    adapter.notifyDataSetChanged();
                });
    }

    private void setQuizEnabledForCurrentUser(String quizId, boolean enabled, Runnable onDone) {
        Map<String, Object> m = new HashMap<>();
        m.put("enabled", enabled);
        m.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("users").document(uid)
                .collection("quizSettings").document(quizId)
                .set(m, SetOptions.merge())
                .addOnSuccessListener(a -> {
                    if (onDone != null) onDone.run();
                })
                .addOnFailureListener(err -> {
                    Toast.makeText(this, "Failed to save: " + err.getMessage(), Toast.LENGTH_LONG).show();
                    if (onDone != null) onDone.run();
                });
    }

    // ---------------- Adapter --------------------

    private class QuizAdapter extends RecyclerView.Adapter<QuizAdapter.VH> {

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_parent_quiz_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            QuizModel q = quizzes.get(position);
            holder.title.setText(q.title != null ? q.title : "Untitled quiz");
            holder.desc.setText(q.description != null ? q.description : "");
            holder.status.setText(q.status != null ? q.status : "");

            holder.btnApprove.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                QuizModel quiz = quizzes.get(pos);
                holder.btnApprove.setEnabled(false);
                holder.btnDisable.setEnabled(false);

                setQuizEnabledForCurrentUser(quiz.id, true, () -> {
                    Toast.makeText(ParentPendingQuizzesActivity.this,
                            "Quiz approved", Toast.LENGTH_SHORT).show();
                    quizzes.remove(pos);
                    notifyItemRemoved(pos);
                });
            });

            holder.btnDisable.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                QuizModel quiz = quizzes.get(pos);
                holder.btnApprove.setEnabled(false);
                holder.btnDisable.setEnabled(false);

                setQuizEnabledForCurrentUser(quiz.id, false, () -> {
                    Toast.makeText(ParentPendingQuizzesActivity.this,
                            "Quiz disabled for this account", Toast.LENGTH_SHORT).show();
                    quizzes.remove(pos);
                    notifyItemRemoved(pos);
                });
            });
        }

        @Override
        public int getItemCount() {
            return quizzes.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView title, desc, status;
            Button btnApprove, btnDisable;
            VH(View v) {
                super(v);
                title = v.findViewById(R.id.tvQuizTitle);
                desc = v.findViewById(R.id.tvQuizDesc);
                status = v.findViewById(R.id.tvQuizStatus);
                btnApprove = v.findViewById(R.id.btnApprove);
                btnDisable = v.findViewById(R.id.btnDisable);
            }
        }
    }

    static class QuizModel {
        String id, title, description, status;
    }
}
