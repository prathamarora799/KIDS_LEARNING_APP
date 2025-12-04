package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

/**
 * KidQuizzesActivity - shows quizzes enabled for this child.
 * No external adapter file — the adapter is an inner class to avoid creating new files.
 */
public class KidQuizzesActivity extends AppCompatActivity {
    private static final String TAG = "KidQuizzesActivity";

    private FirebaseFirestore db;
    private String childId;
    private RecyclerView rv;
    private KidQuizAdapter adapter;
    private final List<KidQuizModel> list = new ArrayList<>();

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_kid_quizzes);

        db = FirebaseFirestore.getInstance();
        childId = getIntent().getStringExtra("childId");
        if (childId == null || childId.isEmpty()) {
            Toast.makeText(this, "Child missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rv = findViewById(R.id.rvKidQuizzes);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new KidQuizAdapter(list);
        rv.setAdapter(adapter);

        loadAvailableQuizzesForChild();
    }

    private void loadAvailableQuizzesForChild() {
        list.clear();
        adapter.notifyDataSetChanged();

        // Preferred path: children/{childId}/quizSettings
        db.collection("children").document(childId)
                .collection("quizSettings")
                .whereEqualTo("enabled", true)
                .get()
                .addOnSuccessListener(qs -> {
                    if (qs == null || qs.isEmpty()) {
                        // fallback to users/{childId}/quizSettings
                        tryFallbackUsersQuizSettings();
                        return;
                    }
                    List<String> ids = new ArrayList<>();
                    for (DocumentSnapshot ds : qs.getDocuments()) ids.add(ds.getId());
                    fetchQuizMetas(ids);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Failed to load quizSettings (children), trying users/...", e);
                    tryFallbackUsersQuizSettings();
                });
    }

    private void tryFallbackUsersQuizSettings() {
        db.collection("users").document(childId)
                .collection("quizSettings")
                .whereEqualTo("enabled", true)
                .get()
                .addOnSuccessListener(qs2 -> {
                    if (qs2 == null || qs2.isEmpty()) {
                        Toast.makeText(this, "No quizzes available", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    List<String> ids = new ArrayList<>();
                    for (DocumentSnapshot ds : qs2.getDocuments()) ids.add(ds.getId());
                    fetchQuizMetas(ids);
                })
                .addOnFailureListener(e2 -> {
                    Log.w(TAG, "Fallback query failed", e2);
                    Toast.makeText(this, "Failed to load quizzes", Toast.LENGTH_SHORT).show();
                });
    }

    private void fetchQuizMetas(List<String> ids) {
        if (ids == null || ids.isEmpty()) return;
        for (String qid : ids) {
            db.collection("quizzes").document(qid).get()
                    .addOnSuccessListener(doc -> {
                        if (doc != null && doc.exists()) {
                            KidQuizModel k = new KidQuizModel();
                            k.id = doc.getId();
                            k.title = doc.contains("title") ? doc.getString("title") : "Quiz";
                            k.description = doc.contains("description") ? doc.getString("description") : "";
                            list.add(k);
                            adapter.notifyDataSetChanged();
                        }
                    })
                    .addOnFailureListener(e -> Log.w(TAG, "Failed load quiz meta " + qid, e));
        }
    }

    // ----------------- inner adapter (no external file) -----------------
    private class KidQuizAdapter extends RecyclerView.Adapter<KidQuizAdapter.VH> {
        private final List<KidQuizModel> data;

        KidQuizAdapter(List<KidQuizModel> d) { this.data = d; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kid_quiz_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            KidQuizModel m = data.get(position);
            holder.title.setText(m.title);
            holder.desc.setText(m.description == null ? "" : m.description);

            holder.btnStart.setOnClickListener(v -> {
                // start QuizPlayActivity
                Intent i = new Intent(KidQuizzesActivity.this, QuizPlayActivity.class);
                i.putExtra("quizId", m.id);
                i.putExtra("childId", childId);
                startActivity(i);
            });
        }

        @Override public int getItemCount() { return data.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView icon;
            TextView title, desc;
            Button btnStart;
            VH(View v) {
                super(v);
                icon = v.findViewById(R.id.ivKidQuizIcon);
                title = v.findViewById(R.id.tvKidQuizTitle);
                desc = v.findViewById(R.id.tvKidQuizDesc);
                btnStart = v.findViewById(R.id.btnStartQuiz);
            }
        }
    }

    // ----------------- model -----------------
    public static class KidQuizModel {
        public String id, title, description;
    }
}
