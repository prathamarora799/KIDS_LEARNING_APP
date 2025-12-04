package com.pratham.final_prj;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.*;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class KidDashboardActivity extends AppCompatActivity {

    private static final String TAG = "KidDashboardActivity";

    private Button btnAlphabets, btnNumbers, btnColorGame, btnMatchGame, btnLogout, btnKidQuizzes;
    private ImageView ivKidAvatar;
    private FirebaseFirestore firestore;
    private String uid;

    private RecyclerView rvCategories;
    private KidCategoryAdapter adapter;
    private final List<KidCategoryAdapter.CategoryModel> categories = new ArrayList<>();

    private ListenerRegistration categoriesListener;
    private ListenerRegistration quizSettingsListener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kid_dashboard);

        btnAlphabets = findViewById(R.id.btnAlphabets);
        btnNumbers = findViewById(R.id.btnNumbers);
        btnColorGame = findViewById(R.id.btnColorGame);
        btnMatchGame = findViewById(R.id.btnMatchGame);
        btnLogout = findViewById(R.id.btnLogout);
        btnKidQuizzes = findViewById(R.id.btnKidQuizzes);
        ivKidAvatar = findViewById(R.id.ivKidAvatar);

        rvCategories = findViewById(R.id.rvKidCategories);
        if (rvCategories != null) {
            rvCategories.setLayoutManager(new LinearLayoutManager(this));
            adapter = new KidCategoryAdapter(this, categories, c -> {
                Intent i = new Intent(KidDashboardActivity.this, CategoryDetailActivity.class);
                i.putExtra("categoryId", c.id);
                i.putExtra("categoryName", c.name);
                i.putExtra("readonly", true);
                startActivity(i);
            });
            rvCategories.setAdapter(adapter);
        } else {
            Log.w(TAG, "rvKidCategories not found in layout");
        }

        firestore = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        if (btnAlphabets != null) btnAlphabets.setOnClickListener(v -> startActivity(new Intent(KidDashboardActivity.this, AlphabetActivity.class)));
        if (btnNumbers != null) btnNumbers.setOnClickListener(v -> startActivity(new Intent(KidDashboardActivity.this, NumberActivity.class)));
        if (btnColorGame != null) btnColorGame.setOnClickListener(v -> startActivity(new Intent(KidDashboardActivity.this, ColorPickerGameActivity.class)));
        if (btnMatchGame != null) btnMatchGame.setOnClickListener(v -> startActivity(new Intent(KidDashboardActivity.this, MatchPictureGameActivity.class)));

        Button btnSketch = findViewById(R.id.btnSketch);
        if (btnSketch != null) btnSketch.setOnClickListener(v -> startActivity(new Intent(KidDashboardActivity.this, SketchActivity.class)));

        if (btnKidQuizzes != null) btnKidQuizzes.setOnClickListener(v -> {
            if (uid == null) {
                Toast.makeText(this, "Please sign in", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(KidDashboardActivity.this, KidQuizzesActivity.class);
            i.putExtra("childId", uid);
            startActivity(i);
        });

        if (btnLogout != null) btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent i = new Intent(KidDashboardActivity.this, LoginActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });

        loadProfilePicture();
        listenCategories();
        listenApprovedQuizCount();
    }

    private void loadProfilePicture() {
        if (uid == null || ivKidAvatar == null) {
            if (ivKidAvatar != null) ivKidAvatar.setImageResource(R.drawable.ic_person_placeholder);
            return;
        }

        firestore.collection("users").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc == null || !doc.exists()) {
                        if (ivKidAvatar != null) ivKidAvatar.setImageResource(R.drawable.ic_person_placeholder);
                        return;
                    }
                    String photo = doc.contains("photoUrl") ? doc.getString("photoUrl") : null;
                    if (photo != null && !photo.isEmpty() && ivKidAvatar != null) {
                        Glide.with(KidDashboardActivity.this)
                                .load(photo)
                                .circleCrop()
                                .into(ivKidAvatar);
                    } else if (ivKidAvatar != null) {
                        ivKidAvatar.setImageResource(R.drawable.ic_person_placeholder);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "loadProfilePicture failed", e);
                    if (ivKidAvatar != null) ivKidAvatar.setImageResource(R.drawable.ic_person_placeholder);
                });
    }

    private void listenCategories() {
        if (categoriesListener != null) categoriesListener.remove();

        categoriesListener = firestore.collection("categories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Log.w(TAG, "categories listener error", e);
                        return;
                    }
                    if (snap == null) return;
                    categories.clear();
                    for (DocumentSnapshot ds : snap.getDocuments()) {
                        KidCategoryAdapter.CategoryModel c = new KidCategoryAdapter.CategoryModel();
                        c.id = ds.getId();
                        c.name = ds.getString("name");
                        categories.add(c);
                    }
                    if (adapter != null) adapter.notifyDataSetChanged();
                });
    }

    private void listenApprovedQuizCount() {
        if (quizSettingsListener != null) quizSettingsListener.remove();

        if (uid == null) {
            if (btnKidQuizzes != null) {
                btnKidQuizzes.setEnabled(false);
                btnKidQuizzes.setText("Quizzes");
            }
            return;
        }

        quizSettingsListener = firestore.collection("users").document(uid)
                .collection("quizSettings")
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Log.w(TAG, "quizSettings listener error", e);
                        if (btnKidQuizzes != null) {
                            btnKidQuizzes.setEnabled(false);
                            btnKidQuizzes.setText("Quizzes");
                        }
                        return;
                    }
                    if (snap == null) {
                        if (btnKidQuizzes != null) {
                            btnKidQuizzes.setEnabled(false);
                            btnKidQuizzes.setText("Quizzes");
                        }
                        return;
                    }

                    int approvedCount = 0;
                    for (DocumentSnapshot ds : snap.getDocuments()) {
                        Boolean enabled = ds.contains("enabled") ? ds.getBoolean("enabled") : null;
                        if (Boolean.TRUE.equals(enabled)) approvedCount++;
                    }

                    if (btnKidQuizzes != null) {
                        if (approvedCount > 0) {
                            btnKidQuizzes.setEnabled(true);
                            btnKidQuizzes.setText("Quizzes (" + approvedCount + ")");
                        } else {
                            btnKidQuizzes.setEnabled(false);
                            btnKidQuizzes.setText("Quizzes");
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (categoriesListener != null) categoriesListener.remove();
        if (quizSettingsListener != null) quizSettingsListener.remove();
        super.onDestroy();
    }
}
