package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;

import com.pratham.final_prj.cloud.GameResult;
import com.pratham.final_prj.GameResultEntity;
import com.pratham.final_prj.ResultRepo;

import java.util.ArrayList;
import java.util.List;

public class ScoreboardActivity extends AppCompatActivity {

    private static final String TAG = "ScoreboardActivity";

    private RecyclerView rv;
    private ScoreboardAdapter adapter;
    private List<GameResult> list = new ArrayList<>();
    private String childId = "child1"; // default; may be overridden by Intent
    private ImageView ivAvatarHeader;
    private Button btnEditProfile;
    private Button btnPendingQuizzes;
    private Button btnLogoutScoreboard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scoreboard);

        String fromIntent = getIntent().getStringExtra("childId");
        if (fromIntent != null && !fromIntent.isEmpty()) childId = fromIntent;

        ivAvatarHeader = findViewById(R.id.ivAvatarHeader);
        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnPendingQuizzes = findViewById(R.id.btnPendingQuizzes);
        btnLogoutScoreboard = findViewById(R.id.btnLogoutScoreboard);

        rv = findViewById(R.id.rvScores);
        if (rv != null) {
            rv.setLayoutManager(new LinearLayoutManager(this));
            adapter = new ScoreboardAdapter(list);
            rv.setAdapter(adapter);
        } else {
            Log.w(TAG, "rvScores not found in layout");
        }

        loadProfileHeader();

        if (btnEditProfile != null) {
            btnEditProfile.setOnClickListener(v -> {
                Intent i = new Intent(ScoreboardActivity.this, EditParentProfileActivity.class);
                i.putExtra("childId", childId);
                startActivity(i);
            });
        }

        if (btnPendingQuizzes != null) {
            btnPendingQuizzes.setOnClickListener(v -> {
                Intent i = new Intent(ScoreboardActivity.this, ParentPendingQuizzesActivity.class);
                i.putExtra("childId", childId);
                startActivity(i);
            });
        }

        if (btnLogoutScoreboard != null) {
            btnLogoutScoreboard.setOnClickListener(v -> {
                FirebaseAuth.getInstance().signOut();
                Intent i = new Intent(ScoreboardActivity.this, LoginActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            });
        }

        fetchResults();
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            new ResultRepo(this).syncPending();
        } catch (Exception e) {
            Log.w(TAG, "syncPending failed", e);
        }
        fetchResults();
        loadProfileHeader();
    }

    private void loadProfileHeader() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference dr = db.collection("users").document(uid);
        dr.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w(TAG, "loadProfileHeader failed", task.getException());
                return;
            }
            DocumentSnapshot ds = task.getResult();
            if (ds == null || !ds.exists()) return;

            String photoUrl = ds.contains("photoUrl") ? ds.getString("photoUrl") : null;
            String name = ds.contains("name") ? ds.getString("name") : null;
            if (name != null && !name.isEmpty()) {
                try {
                    android.widget.TextView tvTitle = findViewById(R.id.tvScoreboardTitle);
                    if (tvTitle != null) tvTitle.setText(name + " — Scoreboard");
                } catch (Exception ignored) {}
            }

            if (photoUrl != null && !photoUrl.isEmpty() && ivAvatarHeader != null) {
                Glide.with(ScoreboardActivity.this)
                        .load(photoUrl).circleCrop()
                        .into(ivAvatarHeader);
            }
        });
    }

    private void fetchResults() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            Toast.makeText(this, "Sign in required", Toast.LENGTH_SHORT).show();
            return;
        }

        // load local results first (off main thread)
        new Thread(() -> {
            try {
                ResultRepo repo = new ResultRepo(this);
                List<GameResultEntity> local = repo.getLocalResults(uid, childId);

                final List<GameResult> converted = new ArrayList<>();
                if (local != null) {
                    for (GameResultEntity ge : local) {
                        GameResult gr = new GameResult();
                        gr.gameName = ge.gameName;
                        gr.score = ge.score;
                        gr.totalQuestions = ge.totalQuestions;
                        gr.correct = ge.correct;
                        gr.incorrect = ge.incorrect;
                        gr.message = ge.message;
                        gr.timestamp = new java.util.Date(ge.timestamp);
                        converted.add(gr);
                    }
                }

                runOnUiThread(() -> {
                    list.clear();
                    list.addAll(converted);
                    if (adapter != null) adapter.notifyDataSetChanged();
                });

                // then fetch remote results from Firestore (users/{uid}/children/{childId}/results)
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                db.collection("users").document(uid)
                        .collection("children").document(childId)
                        .collection("results")
                        .orderBy("timestamp", Query.Direction.DESCENDING)
                        .get()
                        .addOnCompleteListener(task -> {
                            if (!task.isSuccessful()) {
                                runOnUiThread(() -> Toast.makeText(ScoreboardActivity.this, "Failed to fetch remote results", Toast.LENGTH_SHORT).show());
                                Log.w(TAG, "fetchResults remote failed", task.getException());
                                return;
                            }
                            QuerySnapshot snapshot = task.getResult();
                            if (snapshot != null && !snapshot.isEmpty()) {
                                for (DocumentSnapshot ds : snapshot.getDocuments()) {
                                    try {
                                        GameResult gr = ds.toObject(GameResult.class);
                                        if (gr != null) list.add(gr);
                                    } catch (Exception ex) {
                                        Log.w(TAG, "Failed converting remote doc to GameResult", ex);
                                    }
                                }
                            }
                            runOnUiThread(() -> {
                                if (adapter != null) adapter.notifyDataSetChanged();
                            });
                        });
            } catch (Exception e) {
                Log.w(TAG, "fetchResults error", e);
                runOnUiThread(() -> Toast.makeText(ScoreboardActivity.this, "Error loading results", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}
